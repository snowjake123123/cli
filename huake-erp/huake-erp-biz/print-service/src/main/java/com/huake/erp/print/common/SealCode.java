package com.huake.erp.print.common;

/**
 * 印章：取单据所属组织在「公司管理」里上传的章，数据里是 seals.编码 → 图片地址
 *
 * @author kian
 * @since 2026-11-02
 */
public enum SealCode {

    /** 公章 */
    OFFICIAL("official", "公章", null),
    /** 合同专用章 */
    CONTRACT("contract", "合同专用章", null),
    /** 财务专用章 */
    FINANCE("finance", "财务专用章", null),
    /** 自定义章一 */
    CUSTOM1("custom1", "自定义章一", "可放英文长条章"),
    /** 自定义章二 */
    CUSTOM2("custom2", "自定义章二", "可放英文长条章"),
    /** 自定义章三 */
    CUSTOM3("custom3", "自定义章三", "可放英文长条章");

    private final String code;
    private final String name;
    private final String hint;

    SealCode(String code, String name, String hint) {
        this.code = code;
        this.name = name;
        this.hint = hint;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getHint() {
        return hint;
    }
}
