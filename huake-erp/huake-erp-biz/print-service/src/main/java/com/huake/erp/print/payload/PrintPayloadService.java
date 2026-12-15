package com.huake.erp.print.payload;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeRequestContextHolder;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizOrderPreAuthorizeVo;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.print.auth.PrintAccess;
import com.huake.erp.print.auth.PrintFieldPermission;
import com.huake.erp.print.auth.PrintPermissionService;
import com.huake.erp.print.common.CommonPartService;
import com.huake.erp.print.common.PrintCommon;
import com.huake.erp.print.common.PrintImageService;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.doc.DocKey;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintDocRegistry;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import com.huake.erp.print.schema.FieldGuards;
import com.huake.erp.print.schema.PrintFieldProfile;
import com.huake.erp.qlprint.QlPrintProtocol;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 组装一次打印的数据（预览、导出、批量、设计器真实单据预览都走这里）：
 * 校验打印权限和数据权限 → 单据取数 → 共用部分、印章、附件 → 输出 JSON（不超过上限）
 *
 * @author kian
 * @since 2026-11-02
 */
@Service
public class PrintPayloadService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final String DATA_SCOPE_USERS = "DATA_SCOPE_USERS";
    private static final String ORG_PREFIX = "org.";
    private static final String ORG_BANK_PROP = "bank";
    private static final List<String> ORG_BANK_FIELDS = List.of(
            "bank", "bankAccountName", "bankName", "bankAccount", "bankSwift", "bankAddress");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ObjectMapper mapper = createMapper();

    private static ObjectMapper createMapper() {
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME_FORMATTER));
        javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ISO_LOCAL_DATE));
        javaTimeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(DateTimeFormatter.ISO_LOCAL_TIME));
        return new ObjectMapper()
                .registerModule(javaTimeModule)
                .setSerializationInclusion(JsonInclude.Include.NON_NULL)
                .configure(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN, true);
    }

    @Resource
    private PrintDocRegistry registry;
    @Resource
    private PrintPermissionService permissionService;
    @Resource
    private PrintBillService billService;
    @Resource
    private CommonPartService commonPartService;
    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;
    @Resource
    private PrintFieldPermission fieldPermission;
    @Resource
    private PrintImageService imageService;

    /**
     * 取一张单据的打印数据
     *
     * @param docCode 单据编码
     * @param id      单据 ID
     * @param fields  模板用到的字段，null 为全部
     * @param params  打印参数（建打印会话时给的，原样带回），没有时为 null
     * @return 打印数据 JSON（UTF-8）；有英文版的字段中英文一起给（xxx、xxxEn），模板里每个字段自己选
     */
    public byte[] payload(String docCode, Long id, List<String> fields, JsonNode params) {
        PrintLoader<?> loader = requireDoc(docCode);
        DocKey doc = PrintDocRegistry.doc(loader);
        PrintAccess access = permissionService.access();
        // 设计器里用真实单据预览时，有模板权限即可
        if (!access.canPrint(docCode) && !access.canView(docCode)) {
            throw new ServiceException(PrintErrorCode.PRINT_NO_PERMISSION);
        }
        checkScope(loader, doc, id);
        PrintRequest request = new PrintRequest(id, fields, params);
        LoadedDoc<?> loaded = loader.load(request);
        PrintCommon common = commonPartService.common(docCode, loaded.owner(), request);
        // 字段权限：合并打印数据类型注解与 field-profile.json 的受控字段（后者可覆盖前者），与详情同一口径
        Set<String> hidden = fieldPermission.hidden(docCode, mergeGuards(loaded.data().getClass(), docCode));
        Set<String> docHidden = new HashSet<>();
        Set<String> orgHidden = new HashSet<>();
        for (String path : hidden) {
            if (path.startsWith(ORG_PREFIX)) {
                orgHidden.add(path);
            } else {
                docHidden.add(path);
            }
        }

        // 先按模板所需组装 extra / extraLists，再对整棵单据树统一执行字段权限过滤
        Object docData = withExtras(docCode, doc.key(), loaded.data(), loaded.owner().source(), request, loader, id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put(doc.key(), docHidden.isEmpty() ? docData : withoutFields(docData, docHidden));
        data.put("org", withoutOrgFields(common.org(), orgHidden));
        data.put("preparer", common.preparer());
        data.put("meta", common.meta());
        data.put("approvals", common.approvals());
        // 单据不给章时没有 seals；附件由用户在预览页勾选后接在单据后面打印
        if (common.seals() != null) {
            data.put("seals", common.seals());
        }
        if (!loaded.attachments().isEmpty()) {
            data.put("attachments", loaded.attachments());
        }
        try {
            byte[] json = mapper.writeValueAsBytes(data);
            if (json.length > QlPrintProtocol.MAX_DATA_BYTES) {
                throw new ServiceException(PrintErrorCode.PRINT_DATA_TOO_LARGE);
            }
            return json;
        } catch (JsonProcessingException e) {
            throw new ServiceException(PrintErrorCode.QL_PRINT_UNAVAILABLE, e);
        }
    }

    /** 合并打印数据类型注解与 field-profile.json 的受控字段映射（配置覆盖注解） */
    private static Map<String, String> mergeGuards(Class<?> dataType, String docCode) {
        Map<String, String> dtoGuards = FieldGuards.of(dataType);
        Map<String, String> profileGuards = PrintFieldProfile.guards(docCode);
        if (dtoGuards.isEmpty()) {
            return profileGuards;
        }
        if (profileGuards.isEmpty()) {
            return dtoGuards;
        }
        Map<String, String> merged = new LinkedHashMap<>(dtoGuards);
        merged.putAll(profileGuards);
        return merged;
    }

    /**
     * 补上详情有、打印数据类型里没有的表头字段和明细表（PrintFieldProfile），按模板实际用到的字段按需组装并加载 detail
     *
     * @param docCode 单据编码
     * @param docKey  单据根键
     * @param doc     单据数据
     * @param source  单据主表数据
     * @param request 打印请求
     * @param loader  单据取数器
     * @param id      单据 ID
     * @return 带补充字段的单据数据；不需要补充字段时原样返回
     */
    private Object withExtras(String docCode, String docKey, Object doc, Object source,
                              PrintRequest request, PrintLoader<?> loader, Long id) {
        String extraPrefix = docKey + ".extra";
        String extraListsPrefix = docKey + ".extraLists";
        boolean usesExtra = request.uses(extraPrefix);
        boolean usesExtraLists = request.uses(extraListsPrefix);
        if (!usesExtra && !usesExtraLists) {
            return doc;
        }
        List<PrintFieldProfile.Extra> usedExtras = List.of();
        if (usesExtra) {
            List<PrintFieldProfile.Extra> allExtras = PrintFieldProfile.extras(docCode);
            boolean allExtraUsed = request.fields() == null || request.fields().contains(extraPrefix);
            usedExtras = allExtraUsed ? allExtras
                    : allExtras.stream().filter(e -> request.uses(extraPrefix + "." + e.prop())).toList();
        }
        List<PrintFieldProfile.ExtraList> usedLists = List.of();
        if (usesExtraLists) {
            List<PrintFieldProfile.ExtraList> allLists = PrintFieldProfile.lists(docCode);
            boolean allListsUsed = request.fields() == null || request.fields().contains(extraListsPrefix);
            usedLists = allListsUsed ? allLists
                    : allLists.stream().filter(list -> request.uses(extraListsPrefix + "." + list.key())).toList();
        }
        if (usedExtras.isEmpty() && usedLists.isEmpty()) {
            return doc;
        }
        boolean needDetail = !usedLists.isEmpty() || usedExtras.stream().anyMatch(e -> e.path() != null);
        Object detail = needDetail ? loader.detail(id) : null;
        if (source == null && detail == null) {
            return doc;
        }
        ObjectNode tree = mapper.valueToTree(doc);
        if (!usedExtras.isEmpty()) {
            ObjectNode extra = tree.putObject("extra");
            for (PrintFieldProfile.Extra e : usedExtras) {
                Object from = e.path() == null ? source : detail;
                if (from != null) {
                    // 路径经过列表时（例如一张单据多个唛头）取第一条
                    List<Object> values = expand(List.of(from), (e.path() == null ? e.prop() : e.path()).split("\\."), 0);
                    putValue(extra, e, values.isEmpty() ? null : values.get(0));
                }
            }
        }
        if (detail != null && !usedLists.isEmpty()) {
            ObjectNode out = tree.putObject("extraLists");
            for (PrintFieldProfile.ExtraList list : usedLists) {
                ArrayNode rows = out.putArray(list.key());
                List<Object> items = expand(List.of(detail), list.path().split("\\."), 0);
                for (Object item : items) {
                    ObjectNode row = rows.addObject();
                    list.columns().forEach(c -> putValue(row, c, BeanUtil.getProperty(item, c.prop())));
                }
            }
        }
        return tree;
    }

    /** 沿路径取明细行：中间经过列表时逐层展开；有的单据详情里这一项是单个对象 */
    private static List<Object> expand(List<Object> from, String[] path, int i) {
        if (i == path.length) {
            return from;
        }
        List<Object> next = new ArrayList<>();
        for (Object o : from) {
            Object value = BeanUtil.getProperty(o, path[i]);
            if (value instanceof Collection<?> c) {
                c.stream().filter(Objects::nonNull).forEach(next::add);
            } else if (value != null) {
                next.add(value);
            }
        }
        return expand(next, path, i + 1);
    }

    /**
     * 按详情的显示方式输出：编码值转文字（未命中时回退原值），日期 yyyy-MM-dd，日期时间 yyyy-MM-dd HH:mm:ss，
     * 是否显示成 是 / 否，图片给完整地址，富文本转成纯文字
     */
    private void putValue(ObjectNode node, PrintFieldProfile.Extra field, Object raw) {
        Object value = raw;
        if (raw != null && field.labels() != null) {
            String label = field.labels().get(String.valueOf(raw));
            value = label != null ? label : raw;
        } else if (raw instanceof Date d) {
            value = DateUtil.format(d, "yyyy-MM-dd");
        } else if (raw instanceof LocalDate d) {
            value = d.toString();
        } else if (raw instanceof LocalDateTime dt) {
            value = dt.format(DATE_TIME_FORMATTER);
        } else if (raw instanceof Boolean b) {
            value = Boolean.TRUE.equals(b) ? "是" : "否";
        } else if (raw instanceof String text) {
            value = "image".equals(field.type()) ? imageService.url(text) : text.contains("<") ? PrintText.plain(text) : text;
        }
        if (value != null) {
            node.set(field.prop(), mapper.valueToTree(value));
        }
    }

    /**
     * 去掉看不到的字段：路径相对单据根键，列表里的字段逐行去掉；有英文版的「字段 + En」一起去掉
     *
     * @param doc    单据数据
     * @param hidden 看不到的字段路径
     * @return 去掉后的数据
     */
    private JsonNode withoutFields(Object doc, Set<String> hidden) {
        JsonNode tree = doc instanceof JsonNode node ? node : mapper.valueToTree(doc);
        for (String path : hidden) {
            drop(tree, path.split("\\."), 0);
        }
        return tree;
    }

    /** 去掉 org 下受单据字段权限隐藏的属性；命中 org.bank 时同步移除全部 6 个银行字段 */
    private Object withoutOrgFields(Object org, Set<String> orgHidden) {
        if (org == null || orgHidden.isEmpty()) {
            return org;
        }
        JsonNode node = mapper.valueToTree(org);
        if (!(node instanceof ObjectNode obj)) {
            return org;
        }
        for (String path : orgHidden) {
            String prop = path.substring(ORG_PREFIX.length());
            if (prop.isEmpty()) {
                continue;
            }
            if (ORG_BANK_PROP.equals(prop)) {
                ORG_BANK_FIELDS.forEach(obj::remove);
            } else {
                drop(obj, prop.split("\\."), 0);
            }
        }
        return obj;
    }

    private static void drop(JsonNode node, String[] segs, int i) {
        if (node instanceof ArrayNode array) {
            array.forEach(item -> drop(item, segs, i));
        } else if (node instanceof ObjectNode obj) {
            if (i == segs.length - 1) {
                obj.remove(segs[i]);
                obj.remove(segs[i] + "En");
            } else {
                drop(obj.get(segs[i]), segs, i + 1);
            }
        }
    }

    /**
     * 设计器搜索真实单据：范围与用户在列表页一致，只查当前组织
     *
     * @param docCode 单据编码
     * @param keyword 关键字
     * @param page    页码
     * @param size    每页条数
     * @return 分页结果
     */
    public Page<PrintRecordItem> records(String docCode, String keyword, int page, int size) {
        PrintLoader<?> loader = requireDoc(docCode);
        if (!permissionService.access().canView(docCode)) {
            throw new ServiceException(PrintErrorCode.PRINT_TEMPLATE_NO_PERMISSION);
        }
        PrintRecordQuery query = new PrintRecordQuery(keyword, SecurityUtil.getUser().getOrgId(), Math.max(1, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE));
        return withMenuKey(billService.menuKey(PrintDocRegistry.doc(loader).code()), () -> loader.records(query));
    }

    /**
     * 校验单据存在、属于当前组织、在当前用户的数据权限内（数据权限与单据详情同一口径：统一详情鉴权）。
     * 统一详情鉴权只看数据权限（总经理不限人员），同租户其他组织的单据也会通过，所以先按单据所属组织拦一次
     * （与列表页、设计器搜索只查当前组织一致；也免得取数时被 WMS 按组织拒绝成「请求参数不合法」）。
     *
     * @param loader 取数器
     * @param doc    单据注解
     * @param id     单据 ID
     */
    public void checkScope(PrintLoader<?> loader, DocKey doc, Long id) {
        Long orgId = id == null ? null : loader.orgOf(id);
        if (orgId == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        if (!orgId.equals(SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NO_DATA_PERMISSION);
        }
        BizOrderPreAuthorizeVo vo = new BizOrderPreAuthorizeVo();
        vo.setOrderType(loader.billType());
        vo.setOrderId(id);
        String menuKey = billService.menuKey(doc.code());
        if (!Boolean.TRUE.equals(withMenuKey(menuKey, () -> preAuthorizeService.check(vo, menuKey)))) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NO_DATA_PERMISSION);
        }
    }

    /**
     * 按单据编码取取数器，没接入的报错
     *
     * @param docCode 单据编码
     * @return 取数器
     */
    public PrintLoader<?> requireDoc(String docCode) {
        PrintLoader<?> loader = registry.get(docCode);
        if (loader == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_SUPPORTED);
        }
        return loader;
    }

    /**
     * 在列表菜单的数据权限下执行：同步设置与恢复 HuakeRequestContextHolder（AccessControlAspect 读取）和
     * HuakeSecurityContextHolder（DataScopeAspect 读取），并在进入与退出时清理当前请求上缓存的 DATA_SCOPE_USERS 属性
     */
    private <R> R withMenuKey(String menuKey, Supplier<R> action) {
        HttpServletRequest prevRequest = HuakeRequestContextHolder.getContext();
        HttpServletRequest prevSecurity = HuakeSecurityContextHolder.getRequestContext();
        HttpServletRequest current = prevRequest != null ? prevRequest : prevSecurity;
        if (current == null && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            current = attributes.getRequest();
        }
        if (current == null || menuKey == null) {
            return action.get();
        }
        HttpServletRequest wrapped = new MenuKeyRequest(current, menuKey);
        current.removeAttribute(DATA_SCOPE_USERS);
        HuakeRequestContextHolder.setContext(wrapped);
        HuakeSecurityContextHolder.setRequestContext(wrapped);
        try {
            return action.get();
        } finally {
            current.removeAttribute(DATA_SCOPE_USERS);
            if (prevRequest == null) {
                HuakeRequestContextHolder.clearContext();
            } else {
                HuakeRequestContextHolder.setContext(prevRequest);
            }
            if (prevSecurity == null) {
                HuakeSecurityContextHolder.clearRequestContext();
            } else {
                HuakeSecurityContextHolder.setRequestContext(prevSecurity);
            }
        }
    }
}
