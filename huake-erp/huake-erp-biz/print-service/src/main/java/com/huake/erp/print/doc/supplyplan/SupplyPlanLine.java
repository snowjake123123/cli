package com.huake.erp.print.doc.supplyplan;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 供货计划单的一行：一个产品的一个备货 SKU。同一产品的几行行号相同，产品各列（编码、名称、标品 / 赠品数量……）
 * 每行都带，模板里按行号合并；产品没有备货 SKU 时只有产品这一行，SKU 各列为空。
 *
 * @param no             行号（产品序号）
 * @param image          缩略图
 * @param productCode    产品编码
 * @param productName    产品名称
 * @param productNameEn  产品名称（英文）
 * @param model          产品型号
 * @param modelEn        产品型号（英文；没填时同中文）
 * @param spec           产品规格
 * @param specEn         产品规格（英文）
 * @param unit           计量单位
 * @param unitEn         计量单位（英文；没填时同中文）
 * @param qty            标品数量
 * @param giftQty        赠品数量
 * @param stockUp        备货方式（库存 / 采购 / 生产 / 委外……）
 * @param skuCode        SKU 编码
 * @param supplier       供货商
 * @param manufacturerNo 厂家货号
 * @param skuQty         SKU 标品数量
 * @param skuGiftQty     SKU 赠品数量
 * @param stock          可用库存（打印时现查）
 * @param cycle          生产周期
 * @param remark         备注
 * @author kian
 * @since 2026-11-07
 */
public record SupplyPlanLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "标品数量", nameEn = "Qty", type = FieldType.NUMBER) BigDecimal qty,
        @PrintField(name = "赠品数量", nameEn = "Free Qty", type = FieldType.NUMBER) BigDecimal giftQty,
        @PrintField(name = "备货方式", nameEn = "Stock-up") String stockUp,
        @PrintField(name = "SKU 编码", nameEn = "SKU") String skuCode,
        @PrintField(name = "供货商", nameEn = "Supplier") String supplier,
        @PrintField(name = "厂家货号", nameEn = "Factory Item No.") String manufacturerNo,
        @PrintField(name = "SKU 标品数量", nameEn = "SKU Qty", type = FieldType.NUMBER, sum = true) BigDecimal skuQty,
        @PrintField(name = "SKU 赠品数量", nameEn = "SKU Free Qty", type = FieldType.NUMBER, sum = true) BigDecimal skuGiftQty,
        @PrintField(name = "可用库存", nameEn = "Available Stock", type = FieldType.NUMBER) BigDecimal stock,
        @PrintField(name = "生产周期", nameEn = "Lead Time") String cycle,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {
}
