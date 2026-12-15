package com.huake.erp.print.doc.purchasechange;

import com.huake.erp.print.schema.PrintField;

/**
 * 采购变更单的供货商（取本版本）
 *
 * @param name    供货商名称
 * @param code    供货商编码
 * @param contact 联系人
 * @param phone   联系电话
 * @author kian
 * @since 2026-11-07
 */
public record PurchaseChangeSupplier(
        @PrintField(name = "供货商名称", nameEn = "Supplier") String name,
        @PrintField(name = "供货商编码", nameEn = "Supplier No.") String code,
        @PrintField(name = "联系人", nameEn = "Attn") String contact,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone) {
}
