package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模板字段类型枚举（co_wr_template_field.field_type）
 * <p>
 * 富文本/文本/数值/百分比/日期/图片/评分/单选/多选；附件类型已废弃（存量兼容展示、不可新选）。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum FieldTypeEnum {

    /**
     * 富文本
     */
    RICH_TEXT(1, "富文本"),

    /**
     * 文本
     */
    TEXT(2, "文本"),

    /**
     * 数值
     */
    NUMBER(3, "数值"),

    /**
     * 百分比
     */
    PERCENT(4, "百分比"),

    /**
     * 日期
     */
    DATE(5, "日期"),

    /**
     * 图片
     */
    IMAGE(6, "图片"),

    /**
     * 评分
     */
    SCORE(7, "评分"),

    /**
     * 单选
     */
    SINGLE_SELECT(8, "单选"),

    /**
     * 多选
     */
    MULTI_SELECT(9, "多选");

    /**
     * 字段类型编码
     */
    private final Integer code;

    /**
     * 字段类型名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 字段类型编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static FieldTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (FieldTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
