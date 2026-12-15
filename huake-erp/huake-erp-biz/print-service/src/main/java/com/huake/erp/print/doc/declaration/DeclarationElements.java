package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 报关要素（报关单、报关委托书、申报要素用）
 *
 * @param declarationType 报关类型（自主报关 / 代理报关）
 * @param recordNo        海关备案号
 * @param manufacturer    生产厂家
 * @param containerNo     集装箱号
 * @param voyage          船名航次
 * @param flightNo        航班号
 * @param waybillNo       提运单号
 * @param approvalNo      批准文号
 * @param licenseNo       许可证号
 * @param exemption       征免性质
 * @param packagingType   包装种类
 * @param itemCount       件数
 * @param attached        随附单证及编号
 * @param netWeight       净重（千克）
 * @param grossWeight     毛重（千克）
 * @author kian
 * @since 2026-11-07
 */
public record DeclarationElements(
        @PrintField(name = "报关类型", nameEn = "Declaration Type") String declarationType,
        @PrintField(name = "海关备案号", nameEn = "Record No.") String recordNo,
        @PrintField(name = "生产厂家", nameEn = "Manufacturer") String manufacturer,
        @PrintField(name = "集装箱号", nameEn = "Container No.") String containerNo,
        @PrintField(name = "船名航次", nameEn = "Vessel / Voyage") String voyage,
        @PrintField(name = "航班号", nameEn = "Flight No.") String flightNo,
        @PrintField(name = "提运单号", nameEn = "B/L No.") String waybillNo,
        @PrintField(name = "批准文号", nameEn = "Approval No.") String approvalNo,
        @PrintField(name = "许可证号", nameEn = "License No.") String licenseNo,
        @PrintField(name = "征免性质", nameEn = "Exemption") String exemption,
        @PrintField(name = "包装种类", nameEn = "Package Type") String packagingType,
        @PrintField(name = "件数", nameEn = "Packages") String itemCount,
        @PrintField(name = "随附单证及编号", nameEn = "Attached Documents") String attached,
        @PrintField(name = "净重（千克）", nameEn = "N.W. (KG)", type = FieldType.NUMBER) BigDecimal netWeight,
        @PrintField(name = "毛重（千克）", nameEn = "G.W. (KG)", type = FieldType.NUMBER) BigDecimal grossWeight) {
}
