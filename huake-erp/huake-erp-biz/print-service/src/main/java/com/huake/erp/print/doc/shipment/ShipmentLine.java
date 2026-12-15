package com.huake.erp.print.doc.shipment;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 出运计划单的一行产品（数量按产品汇总各 SKU，与旧版打印一致）
 *
 * @param no            行号
 * @param image         缩略图
 * @param saleCode      销售订单编号
 * @param productCode   产品编码
 * @param productName   产品名称
 * @param productNameEn 产品名称（英文）
 * @param model         产品型号
 * @param modelEn       产品型号（英文）
 * @param spec          产品规格
 * @param specEn        产品规格（英文）
 * @param unit          计量单位
 * @param unitEn        计量单位（英文）
 * @param unitSymbol 计量单位符号（例如 pcs）
 * @param orderQty      订单数量
 * @param shouldQty     应发数量
 * @param plannedQty    计划发货数量
 * @param price         单价
 * @param amount        金额
 * @param packing       包装方式
 * @param packingEn     包装方式（英文）
 * @author kian
 * @since 2026-11-07
 */
public record ShipmentLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleCode,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "计量单位符号", nameEn = "Unit Symbol") String unitSymbol,
        @PrintField(name = "订单数量", nameEn = "Order Qty", type = FieldType.NUMBER, sum = true) BigDecimal orderQty,
        @PrintField(name = "应发数量", nameEn = "Qty Due", type = FieldType.NUMBER, sum = true) BigDecimal shouldQty,
        @PrintField(name = "计划发货数量", nameEn = "Ship Qty", type = FieldType.NUMBER, sum = true) BigDecimal plannedQty,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "包装方式", nameEn = "Packing", en = true) String packing,
        String packingEn) {
}
