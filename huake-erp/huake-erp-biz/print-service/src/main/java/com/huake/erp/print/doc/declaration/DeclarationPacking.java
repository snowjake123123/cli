package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 装箱明细的一行：一个包裹组（若干相同的箱子）里的一种产品。同一包裹组的几行箱号段、箱数、总净重 / 毛重、体积相同，
 * 只在第一行给（合计不重复算），模板按包裹组编码合并。
 *
 * @param group         包裹组编码
 * @param cartonNo      箱号段（例如 1-10）
 * @param cartons       箱数
 * @param cartonUnit    包装单位
 * @param cartonUnitEn  包装单位（英文；没填时同中文）
 * @param productCode   产品编码
 * @param productName   产品名称
 * @param productNameEn 产品名称（英文）
 * @param hsCode        海关编码
 * @param qtyPerCarton  每箱数量
 * @param qty           总数量
 * @param netPerCarton  每箱净重
 * @param grossPerCarton 每箱毛重
 * @param netWeight     总净重
 * @param grossWeight   总毛重
 * @param size          箱规（长×宽×高 cm）
 * @param volume        总体积（m³）
 * @param packing       包装方式
 * @param packingEn     包装方式（英文；没填时同中文）
 * @author kian
 * @since 2026-11-07
 */
public record DeclarationPacking(
        @PrintField(name = "包裹组", nameEn = "Group") String group,
        @PrintField(name = "箱号", nameEn = "C/No.") String cartonNo,
        @PrintField(name = "箱数", nameEn = "CTNs", type = FieldType.NUMBER, sum = true) Integer cartons,
        @PrintField(name = "包装单位", nameEn = "Package Unit", en = true) String cartonUnit,
        String cartonUnitEn,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "海关编码", nameEn = "HS Code") String hsCode,
        @PrintField(name = "每箱数量", nameEn = "Qty/CTN", type = FieldType.NUMBER) BigDecimal qtyPerCarton,
        @PrintField(name = "总数量", nameEn = "Total Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "每箱净重", nameEn = "N.W./CTN", type = FieldType.NUMBER) BigDecimal netPerCarton,
        @PrintField(name = "每箱毛重", nameEn = "G.W./CTN", type = FieldType.NUMBER) BigDecimal grossPerCarton,
        @PrintField(name = "总净重", nameEn = "N.W. (KG)", type = FieldType.NUMBER, sum = true) BigDecimal netWeight,
        @PrintField(name = "总毛重", nameEn = "G.W. (KG)", type = FieldType.NUMBER, sum = true) BigDecimal grossWeight,
        @PrintField(name = "箱规", nameEn = "Carton Size (cm)") String size,
        @PrintField(name = "总体积", nameEn = "Meas. (CBM)", type = FieldType.NUMBER, sum = true) BigDecimal volume,
        @PrintField(name = "包装方式", nameEn = "Packing", en = true) String packing,
        String packingEn) {
}
