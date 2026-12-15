package com.huake.erp.print.doc.quotation;

import com.huake.erp.print.schema.PrintField;

/**
 * 报价单的客户
 *
 * @param name     客户名称
 * @param code     客户编码
 * @param country  国家
 * @param countryEn 国家（英文；没填时同中文）
 * @param contact  联系人
 * @param phone    联系电话
 * @param address  客户地址（客户资料里的公司地址）
 * @param postCode 邮政编码
 * @author kian
 * @since 2026-11-04
 */
public record QuotationCustomer(
        @PrintField(name = "客户名称", nameEn = "Buyer") String name,
        @PrintField(name = "客户编码", nameEn = "Customer No.") String code,
        @PrintField(name = "国家", nameEn = "Country", en = true) String country,
        String countryEn,
        @PrintField(name = "联系人", nameEn = "Attn") String contact,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone,
        @PrintField(name = "客户地址", nameEn = "Address") String address,
        @PrintField(name = "邮政编码", nameEn = "Postcode") String postCode) {
}
