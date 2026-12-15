package com.huake.erp.print.doc.domestic;

import com.huake.erp.print.schema.PrintField;

/**
 * 内销订单的客户
 *
 * @param name    客户名称
 * @param code    客户编码
 * @param contact 联系人
 * @param phone   联系电话
 * @param address 收货地址（运输方案里的客户地址）
 * @author kian
 * @since 2026-11-04
 */
public record DomesticOrderCustomer(
        @PrintField(name = "客户名称", nameEn = "Buyer") String name,
        @PrintField(name = "客户编码", nameEn = "Customer No.") String code,
        @PrintField(name = "联系人", nameEn = "Attn") String contact,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone,
        @PrintField(name = "收货地址", nameEn = "Delivery Address") String address) {
}
