package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 报关单证的一行产品（产品合并过时为合并后的产品；含运费金额 = 金额 + 运费平均分摊，与旧版一致）
 *
 * @param no            行号
 * @param image         缩略图
 * @param saleOrder     销售订单编号
 * @param productCode   产品编码
 * @param productName   产品名称
 * @param productNameEn 产品名称（英文）
 * @param model         产品型号
 * @param modelEn       产品型号（英文）
 * @param spec          产品规格
 * @param specEn        产品规格（英文）
 * @param customsName   海关品名
 * @param customsNameEn 海关品名（英文；没填时同中文）
 * @param hsCode        海关编码
 * @param unit          计量单位
 * @param unitEn        计量单位（英文）
 * @param unitSymbol 计量单位符号（例如 pcs）
 * @param qty           数量
 * @param price         单价
 * @param amount        金额
 * @param amountFreight 含运费金额
 * @param originCountry 原产国家
 * @param goodsSource   境内货源地
 * @param destination   最终目的国
 * @param exemption     征免（报关要素里的征免性质）
 * @param packing       包装方式
 * @param packingEn     包装方式（英文）
 * @param remark        备注
 * @author kian
 * @since 2026-11-07
 */
public record DeclarationLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "销售订单编号", nameEn = "Sales Order No.") String saleOrder,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "海关品名", nameEn = "Customs Name", en = true) String customsName,
        String customsNameEn,
        @PrintField(name = "海关编码", nameEn = "HS Code") String hsCode,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "计量单位符号", nameEn = "Unit Symbol") String unitSymbol,
        @PrintField(name = "数量", nameEn = "Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "含运费金额", nameEn = "Amount incl. Freight", type = FieldType.MONEY, sum = true) BigDecimal amountFreight,
        @PrintField(name = "原产国家", nameEn = "Country of Origin") String originCountry,
        @PrintField(name = "境内货源地", nameEn = "Domestic Source") String goodsSource,
        @PrintField(name = "最终目的国", nameEn = "Final Destination") String destination,
        @PrintField(name = "征免", nameEn = "Exemption") String exemption,
        @PrintField(name = "包装方式", nameEn = "Packing", en = true) String packing,
        String packingEn,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {
}
