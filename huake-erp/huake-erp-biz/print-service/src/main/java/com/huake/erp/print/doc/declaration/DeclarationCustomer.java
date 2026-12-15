package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.PrintField;

/**
 * 报关单证的客户（境外收货人）
 *
 * @param name    客户名称
 * @param address 客户地址
 * @param country 客户所在国家
 * @param countryEn 客户所在国家（英文；没填时同中文）
 * @param contact 联系人
 * @param phone   联系电话
 * @param consigneeUnit     收件单位（销售订单运输方案里的客户地址）
 * @param consignee         收件人
 * @param consigneePhone    收件人电话
 * @param consigneeEmail    收件人邮箱
 * @param consigneeAddress  收件地址
 * @param consigneePostCode 收件邮编
 * @author kian
 * @since 2026-11-07
 */
public record DeclarationCustomer(
        @PrintField(name = "客户名称", nameEn = "Buyer") String name,
        @PrintField(name = "客户地址", nameEn = "Address") String address,
        @PrintField(name = "客户国家", nameEn = "Country", en = true) String country,
        String countryEn,
        @PrintField(name = "联系人", nameEn = "Attn") String contact,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone,
        @PrintField(name = "收件单位", nameEn = "Consignee") String consigneeUnit,
        @PrintField(name = "收件人", nameEn = "Attn") String consignee,
        @PrintField(name = "收件人电话", nameEn = "Tel") String consigneePhone,
        @PrintField(name = "收件人邮箱", nameEn = "Email") String consigneeEmail,
        @PrintField(name = "收件地址", nameEn = "Delivery Address") String consigneeAddress,
        @PrintField(name = "收件邮编", nameEn = "Post Code") String consigneePostCode) {
}
