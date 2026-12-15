package com.huake.erp.print.doc.shipment;

import com.huake.erp.print.schema.PrintField;

/**
 * 出运计划单的客户
 *
 * @param name    客户名称
 * @param country 国家
 * @param countryEn 国家（英文；没填时同中文）
 * @author kian
 * @since 2026-11-07
 */
public record ShipmentCustomer(
        @PrintField(name = "客户名称", nameEn = "Buyer") String name,
        @PrintField(name = "国家", nameEn = "Country", en = true) String country,
        String countryEn) {
}
