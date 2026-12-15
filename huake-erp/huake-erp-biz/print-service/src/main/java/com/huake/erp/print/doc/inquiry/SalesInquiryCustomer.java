package com.huake.erp.print.doc.inquiry;

import com.huake.erp.print.schema.PrintField;

/**
 * 销售询价单的客户
 *
 * @param name    客户名称
 * @param code    客户编码
 * @param country 所属国家
 * @param countryEn 所属国家（英文；没填时同中文）
 * @author kian
 * @since 2026-11-05
 */
public record SalesInquiryCustomer(
        @PrintField(name = "客户名称", nameEn = "Customer") String name,
        @PrintField(name = "客户编码", nameEn = "Customer No.") String code,
        @PrintField(name = "所属国家", nameEn = "Country", en = true) String country,
        String countryEn) {
}
