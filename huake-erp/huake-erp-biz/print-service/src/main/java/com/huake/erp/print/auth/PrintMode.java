package com.huake.erp.print.auth;

import java.util.Arrays;

/**
 * 新版打印的两种打印方式（用户 2026-11-09 定）：两个按钮、两个权限，久火云印按方式分开记用户最近用的模板。
 *
 * @author kian
 * @since 2026-11-09
 */
public enum PrintMode {

    /** 打印预览：一次只能一张；基础按钮，跟随菜单授权 */
    SINGLE("single", ":print:single"),
    /** 批量打印：可以多张；高级按钮，要单独授权 */
    BATCH("batch", ":print:batch");

    private final String code;
    private final String suffix;

    PrintMode(String code, String suffix) {
        this.code = code;
        this.suffix = suffix;
    }

    /**
     * 打印方式编码（接口参数、久火云印会话里用）
     *
     * @return single / batch
     */
    public String getCode() {
        return code;
    }

    /**
     * 按钮权限 = 单据权限前缀 + 后缀
     *
     * @param prefix 单据的按钮权限前缀（PrintBillInfo.permissionPrefix）
     * @return 按钮权限
     */
    public String permission(String prefix) {
        return prefix + suffix;
    }

    /**
     * 由编码找打印方式
     *
     * @param code single / batch
     * @return 打印方式；不认识时 null
     */
    public static PrintMode of(String code) {
        return Arrays.stream(values()).filter(m -> m.code.equals(code)).findFirst().orElse(null);
    }
}
