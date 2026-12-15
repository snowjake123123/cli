package com.huake.erp.print.doc.packing;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 装箱明细的一行：一个包裹组（若干相同的箱子）里的一种产品。同一组的箱号段、箱数、净毛重、体积只放在第一行，模板按包裹组合并
 *
 * @param group       包裹组编码
 * @param cartonNo    箱号段（例如 1-10）
 * @param cartons     箱数
 * @param cartonUnit  包装单位
 * @param cartonUnitEn 包装单位（英文；没填时同中文）
 * @param productCode 产品编码
 * @param productName 产品名称
 * @param productNameEn 产品名称（英文；没填时同中文）
 * @param qty         打包数量
 * @param netWeight   净重
 * @param grossWeight 毛重
 * @param size        箱规（长×宽×高 cm）
 * @param volume      体积（m³）
 * @author kian
 * @since 2026-11-07
 */
public record PackingBox(
        @PrintField(name = "包裹组", nameEn = "Group") String group,
        @PrintField(name = "箱号", nameEn = "C/No.") String cartonNo,
        @PrintField(name = "箱数", nameEn = "CTNs", type = FieldType.NUMBER, sum = true) Integer cartons,
        @PrintField(name = "包装单位", nameEn = "Package Unit", en = true) String cartonUnit,
        String cartonUnitEn,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "打包数量", nameEn = "Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "净重", nameEn = "N.W. (KG)", type = FieldType.NUMBER, sum = true) BigDecimal netWeight,
        @PrintField(name = "毛重", nameEn = "G.W. (KG)", type = FieldType.NUMBER, sum = true) BigDecimal grossWeight,
        @PrintField(name = "箱规", nameEn = "Carton Size (cm)") String size,
        @PrintField(name = "体积", nameEn = "Meas. (CBM)", type = FieldType.NUMBER, sum = true) BigDecimal volume) {
}
