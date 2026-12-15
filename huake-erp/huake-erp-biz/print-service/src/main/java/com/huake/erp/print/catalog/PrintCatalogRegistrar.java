package com.huake.erp.print.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.huake.erp.print.client.QlPrintClient;
import com.huake.erp.print.client.QlPrintProperties;
import com.huake.erp.print.doc.DocKey;
import com.huake.erp.print.doc.PrintDocRegistry;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.payload.PrintBillInfo;
import com.huake.erp.print.payload.PrintBillService;
import com.huake.erp.print.schema.PrintFieldProfile;
import com.huake.erp.print.schema.SchemaGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 启动后把单据目录、字段字典推给久火云印（内容没变的久火云印会跳过）。
 * <ul>
 *     <li>带目录版本 catalogVersion（本次构建的时间）：回滚、旧版本实例重启时推来的旧目录，久火云印不接收，
 *     不会把新单据标成不可用（REV-0005 P2-1）；</li>
 *     <li>推送失败按 1、5、15、60 分钟退避重试，不用等下次发版（久火云印暂时不可用不影响 ERP 启动）；</li>
 *     <li>接不上的单据（没登记、没有打印按钮）也推过去，带上原因，管理后台的模板库里显示「未接入」和原因（REV-0005 P2-7）；</li>
 *     <li>目录是久火云印的通用树（用户 2026-11-06），久火 ERP 注册「模块 → 单据」两层。</li>
 * </ul>
 * 预置模板不在这里：在管理后台「打印模板（新）」里打开久火云印直接设计（用户 2026-11-05 定）。
 *
 * @author kian
 * @since 2026-11-02
 */
@Slf4j
@Component
public class PrintCatalogRegistrar {

    /** 失败后的重试间隔（分钟） */
    private static final long[] RETRY_MINUTES = {1, 5, 15, 60};
    /** 接不上的单据放在这个模块下 */
    private static final String UNRESOLVED_MODULE = "unresolved";

    @Resource
    private PrintDocRegistry registry;
    @Resource
    private PrintBillService billService;
    @Resource
    private QlPrintClient client;
    @Resource
    private QlPrintProperties properties;
    /** 构建信息（没有时为空）：按类型注入，字段名不能叫 buildProperties（@Resource 会按名字拿到 BuildProperties 本身） */
    @Autowired
    private ObjectProvider<BuildProperties> buildInfo;

    private final ScheduledExecutorService retries = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ql-print-catalog");
        t.setDaemon(true);
        return t;
    });

    /**
     * 应用启动完成后注册
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (!properties.enabled()) {
            log.info("没有配置久火云印（QL_PRINT_BASE_URL、QL_PRINT_APP_SECRET），新版打印不可用");
            return;
        }
        // 目录在启动线程里生成：单据英文名要读 classpath 下的菜单翻译，公共线程池的线程用不了应用的类加载器（打包运行时读不到）
        Map<String, Object> catalog;
        try {
            catalog = catalog();
        } catch (Exception e) {
            log.warn("新版打印字典生成失败，下次启动再试：{}", e.getMessage());
            return;
        }
        retries.execute(() -> push(catalog, 0));
    }

    /**
     * 立即重新注册（例如改了单据登记或菜单之后）；要在能读到应用资源的线程里调，例如请求线程
     *
     * @return 久火云印的统计 { docs, schemasChanged, skipped? }
     */
    public JsonNode register() {
        return client.putCatalog(catalog());
    }

    @PreDestroy
    void stop() {
        retries.shutdownNow();
    }

    private void push(Map<String, Object> catalog, int attempt) {
        try {
            JsonNode res = client.putCatalog(catalog);
            log.info("新版打印字典已注册：{}", res);
        } catch (Exception e) {
            if (attempt >= RETRY_MINUTES.length) {
                log.warn("新版打印字典注册失败，已重试 {} 次，下次启动再试：{}", attempt, e.getMessage());
                return;
            }
            long delay = RETRY_MINUTES[attempt];
            log.warn("新版打印字典注册失败，{} 分钟后重试：{}", delay, e.getMessage());
            retries.schedule(() -> push(catalog, attempt + 1), delay, TimeUnit.MINUTES);
        }
    }

    /**
     * 目录（久火云印的通用目录树，任意层级，见久火云印 server/catalog/service.js）：
     * 久火 ERP 注册两层——模块（分组节点）→ 单据（打印对象节点，doc 里带字段字典）；接不上的单据放在「未接入的单据」分组，doc.issue 是原因。
     * 模块和单据按 ERP 菜单栏的顺序排（单据列表菜单在菜单树里的位置，PrintBillInfo#MENU_ORDER；用户 2026-11-09），模块的先后跟着它下面排第一的单据
     *
     * @return { catalogVersion, nodes: [...] }
     */
    public Map<String, Object> catalog() {
        Map<String, Map<String, Object>> modules = new LinkedHashMap<>();
        List<Map<String, Object>> unresolved = new ArrayList<>();
        // 名称、模块、菜单位置从单据登记和菜单查
        List<Map.Entry<PrintLoader<?>, PrintBillInfo>> docs = new ArrayList<>();
        for (PrintLoader<?> loader : registry.all()) {
            DocKey doc = PrintDocRegistry.doc(loader);
            PrintBillService.Resolved resolved = billService.resolve(doc.code());
            if (resolved.info() == null) {
                unresolved.add(node(doc.code(), doc.code(), null, Map.of("issue", resolved.problem())));
            } else {
                docs.add(Map.entry(loader, resolved.info()));
            }
        }
        docs.sort(Map.Entry.comparingByValue(PrintBillInfo.MENU_ORDER));
        for (Map.Entry<PrintLoader<?>, PrintBillInfo> e : docs) {
            PrintLoader<?> loader = e.getKey();
            DocKey doc = PrintDocRegistry.doc(loader);
            PrintBillInfo bill = e.getValue();
            Map<String, Object> module = modules.computeIfAbsent(bill.moduleCode(), k -> node(bill.moduleCode(), bill.moduleName(), bill.moduleNameEn(), null));
            childrenOf(module).add(node(doc.code(), bill.name(), bill.nameEn(),
                    Map.of("fields", PrintFieldProfile.apply(doc.code(), doc.key(), SchemaGenerator.generate(loader.type(), doc.key(), bill.name(), bill.nameEn())))));
        }
        if (!unresolved.isEmpty()) {
            Map<String, Object> m = node(UNRESOLVED_MODULE, "未接入的单据", "Not connected", null);
            childrenOf(m).addAll(unresolved);
            modules.put(UNRESOLVED_MODULE, m);
        }
        Map<String, Object> catalog = new LinkedHashMap<>();
        BuildProperties build = buildInfo.getIfAvailable();
        // 没有构建信息（在 IDE 里直接运行）时不带版本，久火云印照收
        if (build != null && build.getTime() != null) {
            catalog.put("catalogVersion", build.getTime().toEpochMilli());
        }
        catalog.put("nodes", new ArrayList<>(modules.values()));
        return catalog;
    }

    /**
     * 目录节点
     *
     * @param code   编码
     * @param name   名称
     * @param nameEn 英文名，可以为空
     * @param doc    打印对象的内容（fields 或 issue）；分组节点为 null
     * @return 节点
     */
    private static Map<String, Object> node(String code, String name, String nameEn, Map<String, Object> doc) {
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("code", code);
        n.put("name", name);
        if (nameEn != null) {
            n.put("nameEn", nameEn);
        }
        if (doc != null) {
            n.put("doc", doc);
        } else {
            n.put("children", new ArrayList<Map<String, Object>>());
        }
        return n;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> childrenOf(Map<String, Object> node) {
        return (List<Map<String, Object>>) node.get("children");
    }
}
