package com.huake.erp.print.auth;

import java.util.Map;
import java.util.Set;

/**
 * 当前用户对各单据的打印权限
 *
 * @param templates 模板权限：单据编码 → view（查看模板）/ design（设计模板）；没有的单据不出现
 * @param printable 打印权限：单据编码 → 能用的打印方式（打印预览、批量打印）；没有的单据不出现
 * @author kian
 * @since 2026-11-02
 */
public record PrintAccess(Map<String, String> templates, Map<String, Set<PrintMode>> printable) {

    /** 查看模板 */
    public static final String VIEW = "view";
    /** 设计模板 */
    public static final String DESIGN = "design";

    /**
     * 能否用这种方式打印这张单据
     *
     * @param docCode 单据编码
     * @param mode    打印方式
     * @return 能打印时 true
     */
    public boolean canPrint(String docCode, PrintMode mode) {
        return printable.getOrDefault(docCode, Set.of()).contains(mode);
    }

    /**
     * 能否打印这张单据（打印预览、批量打印有一个即可）
     *
     * @param docCode 单据编码
     * @return 能打印时 true
     */
    public boolean canPrint(String docCode) {
        return printable.containsKey(docCode);
    }

    /**
     * 能否设计这张单据的模板
     *
     * @param docCode 单据编码
     * @return 能设计时 true
     */
    public boolean canDesign(String docCode) {
        return DESIGN.equals(templates.get(docCode));
    }

    /**
     * 能否查看这张单据的模板（设计权限包含查看）
     *
     * @param docCode 单据编码
     * @return 能查看时 true
     */
    public boolean canView(String docCode) {
        return templates.containsKey(docCode);
    }
}
