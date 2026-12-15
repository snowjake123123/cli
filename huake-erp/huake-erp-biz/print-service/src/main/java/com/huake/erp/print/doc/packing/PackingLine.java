package com.huake.erp.print.doc.packing;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 拣配包装单的一行产品
 *
 * @param no           行号
 * @param image        缩略图
 * @param saleOrder    销售订单编号
 * @param productCode  产品编码
 * @param skuCode      SKU 编码
 * @param productName  产品名称
 * @param productNameEn 产品名称（英文；没填时同中文）
 * @param model        产品型号
 * @param modelEn      产品型号（英文；没填时同中文）
 * @param spec         产品规格
 * @param specEn       产品规格（英文；没填时同中文）
 * @param unit         计量单位
 * @param unitEn       计量单位（英文；没填时同中文）
 * @param orderQty     订单数量
 * @param sendQty      发货数量
 * @param packedQty    包装数量
 * @param packageCount 内装数量
 * @param packageUnit  包装单位
 * @param packageUnitEn 包装单位（英文；没填时同中文）
 * @param parcelCode   包裹编号
 * @author kian
 * @since 2026-11-07
 */
public record PackingLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleOrder,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "SKU 编码", nameEn = "SKU") String skuCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "订单数量", nameEn = "Order Qty", type = FieldType.NUMBER, sum = true) BigDecimal orderQty,
        @PrintField(name = "发货数量", nameEn = "Ship Qty", type = FieldType.NUMBER, sum = true) BigDecimal sendQty,
        @PrintField(name = "包装数量", nameEn = "Packed Qty", type = FieldType.NUMBER, sum = true) BigDecimal packedQty,
        @PrintField(name = "内装数量", nameEn = "Qty/CTN", type = FieldType.NUMBER) BigDecimal packageCount,
        @PrintField(name = "包装单位", nameEn = "Package Unit", en = true) String packageUnit,
        String packageUnitEn,
        @PrintField(name = "包裹编号", nameEn = "Parcel No.") String parcelCode) {
}
