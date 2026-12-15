package com.huake.erp.print.doc.packing;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 箱贴的记录：一个包裹组（若干相同的箱子）一条，按箱数复制成每箱一张（标签模板的记录来源，份数取 cartons）。
 * 每张箱贴的箱号用标签的总序号 {serial.no}（包裹组按顺序展开，与装箱单箱号段一致），共几箱用 {serial.total}。
 *
 * @param group         包裹组编码
 * @param cartonNo      箱号段（例如 1-10）
 * @param cartons       箱数（箱贴份数）
 * @param cartonUnit    包装单位
 * @param cartonUnitEn  包装单位（英文；没填时同中文）
 * @param productCode   产品编码（组里多种产品时用「、」连接）
 * @param productName   产品名称（组里多种产品时用「、」连接）
 * @param productNameEn 产品名称（英文；没填时同中文）
 * @param model         产品型号（组里多种产品时用「、」连接）
 * @param modelEn       产品型号（英文；没填时同中文）
 * @param contents      每箱内容：每种产品「名称 × 每箱数量」，一种一行
 * @param contentsEn    每箱内容（英文；没填时同中文）
 * @param qtyPerCarton  每箱数量（组里各产品每箱数量之和）
 * @param netWeight     每箱净重
 * @param grossWeight   每箱毛重
 * @param size          箱规（长×宽×高）
 * @param volume        每箱体积
 * @param saleOrder     销售订单编号（组里产品所属的订单，多个时用「、」连接）
 * @param barcode       条码内容：组里只有一种产品时为产品编码，混装时为空（条码不能放多个编码）
 * @author kian
 * @since 2026-11-09
 */
public record PackingCarton(
        @PrintField(name = "包裹组", nameEn = "Group") String group,
        @PrintField(name = "箱号段", nameEn = "C/No.") String cartonNo,
        @PrintField(name = "箱数", nameEn = "CTNs", type = FieldType.NUMBER, copies = true) Integer cartons,
        @PrintField(name = "包装单位", nameEn = "Package Unit", en = true) String cartonUnit,
        String cartonUnitEn,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "每箱内容", nameEn = "Contents", en = true) String contents,
        String contentsEn,
        @PrintField(name = "每箱数量", nameEn = "Qty/CTN", type = FieldType.NUMBER) BigDecimal qtyPerCarton,
        @PrintField(name = "每箱净重", nameEn = "N.W./CTN", type = FieldType.NUMBER) BigDecimal netWeight,
        @PrintField(name = "每箱毛重", nameEn = "G.W./CTN", type = FieldType.NUMBER) BigDecimal grossWeight,
        @PrintField(name = "箱规", nameEn = "Meas.") String size,
        @PrintField(name = "每箱体积", nameEn = "CBM/CTN", type = FieldType.NUMBER) BigDecimal volume,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleOrder,
        @PrintField(name = "条码（单一产品的编码）", nameEn = "Barcode") String barcode) {
}
