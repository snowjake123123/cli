package com.huake.erp.print.doc.salechange;

import com.huake.erp.print.schema.PrintField;

/**
 * 销售变更单的客户（变更后版本）
 *
 * @param name    客户名称
 * @param code    客户编码
 * @param contact 联系人
 * @param phone   联系电话
 * @author kian
 * @since 2026-11-06
 */
public record SaleChangeCustomer(
        @PrintField(name = "客户名称", nameEn = "Buyer") String name,
        @PrintField(name = "客户编码", nameEn = "Customer No.") String code,
        @PrintField(name = "联系人", nameEn = "Attn") String contact,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone) {
}
