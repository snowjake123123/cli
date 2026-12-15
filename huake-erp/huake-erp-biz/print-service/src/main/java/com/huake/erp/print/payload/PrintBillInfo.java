package com.huake.erp.print.payload;

import java.util.Comparator;
import java.util.List;

/**
 * 单据的名称、模块、菜单和打印权限：由单据编码从单据登记（sys_rule_bill）、菜单（sys_menu）和菜单翻译（menu.{菜单ID}）查出，
 * 不在代码里写（用户 2026-11-05 定），管理后台改了单据名、模块名或菜单，打印跟着变。
 *
 * @param billId           单据登记 ID（sys_rule_bill.id，系统参数「单据印模调取控制」里存的就是它）
 * @param code             单据编码（sys_rule_bill.bill_code）
 * @param name             单据中文名（sys_rule_bill.bill_name）
 * @param nameEn           单据英文名（单据菜单的英文翻译，没有时同中文）
 * @param moduleCode       模块编码（sys_rule_bill.module_id，即一级菜单 ID）
 * @param moduleName       模块中文名（一级菜单名）
 * @param moduleNameEn     模块英文名（一级菜单的英文翻译，没有时同中文）
 * @param menuKey          单据的列表菜单 ID（数据权限按它计算）
 * @param permissionPrefix 新版打印按钮的权限前缀：「打印」按钮组的权限去掉末尾的 :print:group 或 :print；
 *                         打印预览、批量打印、查看模板、设计模板 = 前缀 + :print:single / :print:batch / :print:template:view / :print:template:design
 * @param menuOrder        列表菜单在菜单树里的位置：从一级菜单到列表菜单，每层依次是 [排序号, 菜单 ID]；
 *                         打印模板库按它排模块和单据，与 ERP 菜单栏的顺序一致（用户 2026-11-09）
 * @author kian
 * @since 2026-11-05
 */
public record PrintBillInfo(
        String billId,
        String code,
        String name,
        String nameEn,
        String moduleCode,
        String moduleName,
        String moduleNameEn,
        String menuKey,
        String permissionPrefix,
        List<Long> menuOrder) {

    /** 按菜单栏顺序：逐层比排序号（同号比菜单 ID），前面各层相同时层数少的在前 */
    public static final Comparator<PrintBillInfo> MENU_ORDER = (a, b) -> {
        List<Long> x = a.menuOrder();
        List<Long> y = b.menuOrder();
        for (int i = 0; i < Math.min(x.size(), y.size()); i++) {
            int c = Long.compare(x.get(i), y.get(i));
            if (c != 0) {
                return c;
            }
        }
        return Integer.compare(x.size(), y.size());
    };
}
