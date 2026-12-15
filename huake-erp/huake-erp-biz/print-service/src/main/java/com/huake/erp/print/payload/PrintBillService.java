package com.huake.erp.print.payload;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.entity.SysMenu;
import com.huake.erp.user.service.SysMenuService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 按单据编码查单据的名称、模块、菜单和打印权限（用户 2026-11-05 定：@PrintDoc 只写单据编码和根键，其余自动查）：
 * <ol>
 *     <li>单据登记 sys_rule_bill：单据名、模块（module_id，一级菜单）、列表菜单（menu_id）；</li>
 *     <li>列表菜单下权限以 :print:group、:printgroup 或 :print 结尾的按钮就是「打印」，权限前缀是去掉这个结尾的部分；</li>
 *     <li>英文名取菜单翻译 menu.{菜单ID}（与菜单栏的英文一致），没有时同中文。</li>
 * </ol>
 * 这两张表不分租户；查到的结果进程内缓存 10 分钟（管理后台改名后稍后生效），查不到的不缓存。
 *
 * @author kian
 * @since 2026-11-02
 */
@Slf4j
@Service
public class PrintBillService {

    private static final long TTL_MS = 10 * 60 * 1000L;
    private static final String GROUP_SUFFIX = ":print:group";
    private static final String PRINTGROUP_SUFFIX = ":printgroup";
    private static final String PRINT_SUFFIX = ":print";

    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    @Resource
    private SysRuleBillService ruleBillService;
    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private MessageSource messageSource;

    private record Cached(PrintBillInfo info, long at) {
    }

    /**
     * 查单据信息的结果
     *
     * @param info    单据信息，查不到时为 null
     * @param problem 查不到的原因（给开发、测试看，久火云印模板库里显示「未接入」），查到时为 null
     */
    public record Resolved(PrintBillInfo info, String problem) {
    }

    /**
     * 单据信息
     *
     * @param code 单据编码
     * @return 单据信息；单据没登记、没有列表菜单或找不到「打印」按钮时为 null（同时记一条错误日志）
     */
    public PrintBillInfo info(String code) {
        return resolve(code).info();
    }

    /**
     * 单据信息，查不到时带原因
     *
     * @param code 单据编码
     * @return 结果
     */
    public Resolved resolve(String code) {
        Cached hit = cache.get(code);
        if (hit != null && System.currentTimeMillis() - hit.at() < TTL_MS) {
            return new Resolved(hit.info(), null);
        }
        Resolved r = load(code);
        if (r.info() != null) {
            cache.put(code, new Cached(r.info(), System.currentTimeMillis()));
        }
        return r;
    }

    /**
     * 单据列表菜单 ID（数据权限按它计算）
     *
     * @param code 单据编码
     * @return 菜单 ID，查不到时为 null
     */
    public String menuKey(String code) {
        PrintBillInfo info = info(code);
        return info == null ? null : info.menuKey();
    }

    private Resolved load(String code) {
        SysRuleBill bill = ruleBillService.getOne(Wrappers.<SysRuleBill>lambdaQuery().eq(SysRuleBill::getBillCode, code).last("LIMIT 1"));
        if (bill == null || bill.getMenuId() == null) {
            String problem = bill == null ? "单据登记（sys_rule_bill）里没有这个单据编码" : "单据登记里没有列表菜单（menu_id）";
            log.error("新版打印：单据 {} 不能打印：{}", code, problem);
            return new Resolved(null, problem);
        }
        List<SysMenu> buttons = sysMenuService.list(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getParentId, bill.getMenuId())
                .and(w -> w.likeLeft(SysMenu::getPermission, GROUP_SUFFIX)
                        .or().likeLeft(SysMenu::getPermission, PRINTGROUP_SUFFIX)
                        .or().likeLeft(SysMenu::getPermission, PRINT_SUFFIX)));
        // 有按钮组（:print:group / :printgroup）时用按钮组（下面挂打印预览、模板等），没有时用单个打印按钮
        SysMenu print = buttons.stream()
                .min(Comparator.comparing((SysMenu m) -> isGroupPermission(m.getPermission()) ? 0 : 1)
                        .thenComparing(SysMenu::getMenuId))
                .orElse(null);
        if (print == null) {
            String problem = "列表菜单（" + bill.getMenuId() + "）下没有「打印」按钮（权限以 "
                    + GROUP_SUFFIX + "、" + PRINTGROUP_SUFFIX + " 或 " + PRINT_SUFFIX + " 结尾）";
            log.error("新版打印：单据 {} 不能打印：{}", code, problem);
            return new Resolved(null, problem);
        }
        String prefix = stripSuffix(print.getPermission());
        SysMenu module = bill.getModuleId() == null ? null : sysMenuService.getById(bill.getModuleId());
        String moduleName = module == null ? "其他" : module.getMenuName();
        return new Resolved(new PrintBillInfo(
                String.valueOf(bill.getId()),
                code,
                bill.getBillName(),
                english(bill.getMenuId(), messageSource.getMessage("bill." + code, null, bill.getBillName(), Locale.ENGLISH)),
                bill.getModuleId() == null ? "other" : String.valueOf(bill.getModuleId()),
                moduleName,
                module == null ? "Other" : english(module.getMenuId(), moduleName),
                String.valueOf(bill.getMenuId()),
                prefix,
                menuOrder(bill.getMenuId())), null);
    }

    /**
     * 列表菜单在菜单树里的位置（PrintBillInfo#menuOrder）：上级链取自 parent_ids（例如 0,7,1640280188538126338），
     * 每层 [排序号, 菜单 ID]，没有排序号的排在同层最后
     *
     * @param menuId 列表菜单 ID
     * @return 从一级菜单到列表菜单的排序键
     */
    private List<Long> menuOrder(Long menuId) {
        SysMenu menu = sysMenuService.getById(menuId);
        if (menu == null) {
            return List.of(Long.MAX_VALUE, menuId);
        }
        List<Long> ids = new ArrayList<>();
        if (menu.getParentIds() != null) {
            Arrays.stream(menu.getParentIds().split(",")).map(String::trim).filter(s -> !s.isEmpty() && !"0".equals(s)).map(Long::valueOf).forEach(ids::add);
        }
        Map<Long, SysMenu> parents = ids.isEmpty() ? Map.of()
                : sysMenuService.listByIds(ids).stream().collect(Collectors.toMap(SysMenu::getMenuId, m -> m, (a, b) -> a));
        List<Long> order = new ArrayList<>();
        for (Long id : ids) {
            SysMenu p = parents.get(id);
            order.add(p == null || p.getOrderNum() == null ? Long.MAX_VALUE : p.getOrderNum());
            order.add(id);
        }
        order.add(menu.getOrderNum() == null ? Long.MAX_VALUE : menu.getOrderNum());
        order.add(menuId);
        return order;
    }

    /** 判断权限标识是否为打印按钮组后缀（:print:group 或 :printgroup） */
    private static boolean isGroupPermission(String permission) {
        return permission.endsWith(GROUP_SUFFIX) || permission.endsWith(PRINTGROUP_SUFFIX);
    }

    /** 剥离打印按钮或按钮组后缀，得到单据按钮权限前缀 */
    private static String stripSuffix(String permission) {
        if (permission.endsWith(GROUP_SUFFIX)) {
            return permission.substring(0, permission.length() - GROUP_SUFFIX.length());
        }
        if (permission.endsWith(PRINTGROUP_SUFFIX)) {
            return permission.substring(0, permission.length() - PRINTGROUP_SUFFIX.length());
        }
        return permission.substring(0, permission.length() - PRINT_SUFFIX.length());
    }

    /** 英文名：菜单的英文（menu.菜单ID）；没有时用 fallback（单据名先取单据类型的英文 bill.编码，再退回中文） */
    private String english(Long menuId, String fallback) {
        String en = messageSource.getMessage("menu." + menuId, null, fallback, Locale.ENGLISH);
        return Objects.requireNonNullElse(en, fallback);
    }
}
