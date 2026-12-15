package com.huake.erp.print.doc.purchase;

import com.huake.erp.print.schema.PrintField;

/**
 * 采购订单的供货商（名称、联系人取订单上的，地址、电话等取供货商档案）
 *
 * @param name       供货商名称
 * @param code       供货商编号
 * @param contact    联系人
 * @param phone      联系电话
 * @param telephone  公司总机
 * @param address    经营地址
 * @param postCode   邮政编码
 * @param creditCode 统一社会信用代码
 * @param bankAccountName 供货商银行账户名称（供货商档案的默认账户；没有默认时取第一个）
 * @param bankName        供货商开户行
 * @param bankAccount     供货商银行账号
 * @author kian
 * @since 2026-11-04
 */
public record PurchaseOrderSupplier(
        @PrintField(name = "供货商名称", nameEn = "Supplier") String name,
        @PrintField(name = "供货商编号", nameEn = "Supplier No.") String code,
        @PrintField(name = "联系人", nameEn = "Attn") String contact,
        @PrintField(name = "联系电话", nameEn = "Tel") String phone,
        @PrintField(name = "公司总机", nameEn = "Switchboard") String telephone,
        @PrintField(name = "经营地址", nameEn = "Address") String address,
        @PrintField(name = "邮政编码", nameEn = "Post Code") String postCode,
        @PrintField(name = "统一社会信用代码", nameEn = "Credit Code") String creditCode,
        @PrintField(name = "供货商账户名称", nameEn = "Account Name") String bankAccountName,
        @PrintField(name = "供货商开户行", nameEn = "Bank") String bankName,
        @PrintField(name = "供货商银行账号", nameEn = "Account No.") String bankAccount) {
}
