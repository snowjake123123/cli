package com.huake.erp.print.doc.production;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 生产订单的一行产品
 *
 * @param no             行号
 * @param image          缩略图
 * @param productCode    产品编码
 * @param productName    产品名称
 * @param productNameEn  产品名称（英文）
 * @param model          产品型号
 * @param modelEn        产品型号（英文）
 * @param spec           产品规格
 * @param specEn         产品规格（英文）
 * @param unit           计量单位
 * @param unitEn         计量单位（英文）
 * @param bomCode        BOM 编码
 * @param bomVersion     BOM 版本
 * @param qty            生产数量
 * @param saleQty        销售数量
 * @param extraQty       补充数量
 * @param cycle          生产周期（天）
 * @param factory        生产单位
 * @param manufacturerNo 厂家货号
 * @param remark         备注
 * @author kian
 * @since 2026-11-07
 */
public record ProductionLine(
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
        @PrintField(name = "BOM 编码", nameEn = "BOM No.") String bomCode,
        @PrintField(name = "BOM 版本", nameEn = "BOM Version") String bomVersion,
        @PrintField(name = "生产数量", nameEn = "Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "销售数量", nameEn = "Sales Qty", type = FieldType.NUMBER, sum = true) BigDecimal saleQty,
        @PrintField(name = "补充数量", nameEn = "Extra Qty", type = FieldType.NUMBER, sum = true) BigDecimal extraQty,
        @PrintField(name = "生产周期（天）", nameEn = "Lead Time (Days)") String cycle,
        @PrintField(name = "生产单位", nameEn = "Factory") String factory,
        @PrintField(name = "厂家货号", nameEn = "Factory Item No.") String manufacturerNo,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {
}
