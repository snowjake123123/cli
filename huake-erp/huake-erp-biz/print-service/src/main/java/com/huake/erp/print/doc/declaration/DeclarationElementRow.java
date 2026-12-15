package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

/**
 * 申报要素的一行：一个产品的一项申报要素（品牌、材质、用途……）。同一产品的几行序号相同，模板按序号合并产品各列；
 * 产品没设申报要素时只有产品一行
 *
 * @param no          序号（产品）
 * @param productName 海关品名（没有时为产品名称）
 * @param hsCode      海关编码
 * @param name        申报要素名称
 * @param value       申报要素内容
 * @author kian
 * @since 2026-11-07
 */
public record DeclarationElementRow(
        @PrintField(name = "序号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "海关品名", nameEn = "Customs Name") String productName,
        @PrintField(name = "海关编码", nameEn = "HS Code") String hsCode,
        @PrintField(name = "申报要素", nameEn = "Element") String name,
        @PrintField(name = "要素内容", nameEn = "Value") String value) {
}
