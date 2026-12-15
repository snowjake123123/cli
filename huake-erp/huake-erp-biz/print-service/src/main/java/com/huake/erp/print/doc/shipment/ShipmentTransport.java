package com.huake.erp.print.doc.shipment;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

/**
 * 出运计划单的运输方案（取启用的第一条）
 *
 * @param plan        运输方案（客户地址 / 国内货代 / 国内仓储……）
 * @param planEn      运输方案（英文）
 * @param mode        运输方式
 * @param modeEn      运输方式（英文）
 * @param carrier     承运商
 * @param recipient   收件单位
 * @param addressee   收件人
 * @param phone       收件人电话
 * @param address     收件地址
 * @param postalCode  邮编
 * @param tracking    运输单号
 * @param contact     联系人
 * @param contactTel  联系电话
 * @param warehousing 入仓日期
 * @param arrival     到港日期
 * @param remark      备注
 * @author kian
 * @since 2026-11-07
 */
public record ShipmentTransport(
        @PrintField(name = "运输方案", nameEn = "Delivery To", en = true) String plan,
        String planEn,
        @PrintField(name = "运输方式", nameEn = "Shipping", en = true) String mode,
        String modeEn,
        @PrintField(name = "承运商", nameEn = "Carrier") String carrier,
        @PrintField(name = "收件单位", nameEn = "Consignee") String recipient,
        @PrintField(name = "收件人", nameEn = "Attn") String addressee,
        @PrintField(name = "收件人电话", nameEn = "Tel") String phone,
        @PrintField(name = "收件地址", nameEn = "Address") String address,
        @PrintField(name = "邮编", nameEn = "Post Code") String postalCode,
        @PrintField(name = "运输单号", nameEn = "Tracking No.") String tracking,
        @PrintField(name = "联系人", nameEn = "Contact") String contact,
        @PrintField(name = "联系电话", nameEn = "Contact Tel") String contactTel,
        @PrintField(name = "入仓日期", nameEn = "Warehousing Date", type = FieldType.DATE) String warehousing,
        @PrintField(name = "到港日期", nameEn = "Arrival Date", type = FieldType.DATE) String arrival,
        @PrintField(name = "运输备注", nameEn = "Shipping Remarks") String remark) {
}
