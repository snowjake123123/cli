package com.huake.erp.print.doc.purchase;

import com.huake.erp.print.schema.PrintField;

/**
 * 采购订单的收货信息（订单「物流信息」）
 *
 * @param unit     收件单位
 * @param name     收件人
 * @param phone    联系电话
 * @param address  收货地址
 * @param postCode 邮政编码
 * @author kian
 * @since 2026-11-04
 */
public record PurchaseOrderReceiver(
        @PrintField(name = "收件单位", nameEn = "Consignee") String unit,
        @PrintField(name = "收件人", nameEn = "Attn") String name,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone,
        @PrintField(name = "收货地址", nameEn = "Delivery Address") String address,
        @PrintField(name = "邮政编码", nameEn = "Post Code") String postCode) {
}
