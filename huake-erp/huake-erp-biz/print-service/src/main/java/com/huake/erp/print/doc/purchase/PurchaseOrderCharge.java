package com.huake.erp.print.doc.purchase;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 采购订单的一项费用
 *
 * @param item   费用名称
 * @param itemEn 费用名称（英文；没填时同中文）
 * @param amount 金额
 * @param remark 备注
 * @author kian
 * @since 2026-11-04
 */
public record PurchaseOrderCharge(
        @PrintField(name = "费用名称", nameEn = "Charge", en = true) String item,
        String itemEn,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {
}
