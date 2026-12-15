package com.huake.erp.print.doc.customform;

import com.huake.erp.print.schema.PrintField;

/**
 * 自定义表单的一个字段（字段名 + 显示值），按表单设计器里的顺序
 *
 * @param name  字段名
 * @param value 字段值（选择器已换成人名 / 部门名，日期范围、多选已拼成文字）
 * @author kian
 * @since 2026-11-07
 */
public record CustomFormField(
        @PrintField(name = "字段名", nameEn = "Field") String name,
        @PrintField(name = "字段值", nameEn = "Value") String value) {
}
