package com.huake.erp.print.doc.inquiry;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 销售询价单的一条报价。一个产品有几条报价就有几行，产品信息（行号、图片、编码、名称、型号、规格、单位、销售备注）每行都带，
 * 模板里按行号合并这些列；没有勾选报价的产品只有一行，报价各列为空。
 *
 * @param no            行号（同一产品相同）
 * @param image         产品图片（建档图片，没有时用询价时上传的图片）
 * @param customerImage 客户图片
 * @param productCode   产品编码
 * @param productName   产品名称
 * @param productNameEn 产品名称（英文）
 * @param model         产品型号
 * @param modelEn       产品型号（英文）
 * @param spec          产品规格
 * @param specEn        产品规格（英文）
 * @param unit          计量单位
 * @param unitEn        计量单位（英文）
 * @param remark        销售备注
 * @param qty           报价数量
 * @param price         单价
 * @param validity      报价有效期（这条报价的）
 * @param packageMode   包装方式（英文，取报价指定的包装）
 * @param packageSize   包装尺寸（长*宽*高）
 * @param pcsPerCarton  内装数量（带单位）
 * @param grossWeight   包装毛重（包装件数 × 单件毛重）
 * @author kian
 * @since 2026-11-05
 */
public record SalesInquiryLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "产品图片", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "客户图片", nameEn = "Customer Photo", type = FieldType.IMAGE) String customerImage,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "销售备注", nameEn = "Remarks") String remark,
        @PrintField(name = "报价数量", nameEn = "Qty", type = FieldType.NUMBER) BigDecimal qty,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "报价有效期", nameEn = "Valid Until", type = FieldType.DATE) String validity,
        @PrintField(name = "包装方式", nameEn = "Packing") String packageMode,
        @PrintField(name = "包装尺寸", nameEn = "Carton Size") String packageSize,
        @PrintField(name = "内装数量", nameEn = "Qty / CTN") String pcsPerCarton,
        @PrintField(name = "包装毛重", nameEn = "G.W.") String grossWeight) {
}
