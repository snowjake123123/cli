package com.huake.erp.print.doc.supplyplan;

import com.huake.erp.print.schema.PrintField;

/**
 * 供货计划单的客户
 *
 * @param name    客户名称
 * @param code    客户编码
 * @param country 客户国家
 * @param countryEn 客户国家（英文；没填时同中文）
 * @author kian
 * @since 2026-11-07
 */
public record SupplyPlanCustomer(
        @PrintField(name = "客户名称", nameEn = "Customer") String name,
        @PrintField(name = "客户编码", nameEn = "Customer No.") String code,
        @PrintField(name = "客户国家", nameEn = "Country", en = true) String country,
        String countryEn) {
}
