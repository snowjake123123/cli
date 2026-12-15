package com.huake.erp.print.schema;

/**
 * 打印字段类型，与 ql-print 字段字典的 type 一致；格式由模板决定，数据只输出原始值
 *
 * @author kian
 * @since 2026-11-02
 */
public enum FieldType {

    /** 文本 */
    TEXT("text"),
    /** 数字 */
    NUMBER("number"),
    /** 金额 */
    MONEY("money"),
    /** 日期（输出 yyyy-MM-dd） */
    DATE("date"),
    /** 图片（输出图片地址） */
    IMAGE("image");

    private final String code;

    FieldType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
