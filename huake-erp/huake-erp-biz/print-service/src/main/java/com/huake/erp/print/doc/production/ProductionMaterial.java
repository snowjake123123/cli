package com.huake.erp.print.doc.production;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 生产订单的一行物料（按 BOM 带出，领料用）
 *
 * @param no            行号
 * @param image         缩略图
 * @param code          物料编码
 * @param name          物料名称
 * @param nameEn        物料名称（英文；没填时同中文）
 * @param model         物料型号
 * @param modelEn       物料型号（英文；没填时同中文）
 * @param spec          物料规格
 * @param specEn        物料规格（英文；没填时同中文）
 * @param unit          计量单位
 * @param unitEn        计量单位（英文；没填时同中文）
 * @param bomCode       所属 BOM 编码
 * @param usage         单位用量
 * @param suggestedQty  建议数量
 * @param qty           领料数量
 * @param receivedQty   已领数量
 * @param returnedQty   退料数量
 * @param stock         可用库存（打印时现查）
 * @param remark        备注
 * @author kian
 * @since 2026-11-07
 */
public record ProductionMaterial(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "物料编码", nameEn = "Material No.") String code,
        @PrintField(name = "物料名称", nameEn = "Material", en = true) String name,
        String nameEn,
        @PrintField(name = "物料型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "物料规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "BOM 编码", nameEn = "BOM No.") String bomCode,
        @PrintField(name = "单位用量", nameEn = "Usage", type = FieldType.NUMBER) BigDecimal usage,
        @PrintField(name = "建议数量", nameEn = "Suggested Qty", type = FieldType.NUMBER, sum = true) BigDecimal suggestedQty,
        @PrintField(name = "领料数量", nameEn = "Issue Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "已领数量", nameEn = "Issued", type = FieldType.NUMBER, sum = true) BigDecimal receivedQty,
        @PrintField(name = "退料数量", nameEn = "Returned", type = FieldType.NUMBER, sum = true) BigDecimal returnedQty,
        @PrintField(name = "可用库存", nameEn = "Available Stock", type = FieldType.NUMBER) BigDecimal stock,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {
}
