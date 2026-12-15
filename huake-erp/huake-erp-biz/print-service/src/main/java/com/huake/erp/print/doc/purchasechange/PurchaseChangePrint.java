package com.huake.erp.print.doc.purchasechange;

import com.huake.erp.print.doc.change.ChangeCharge;
import com.huake.erp.print.doc.change.ChangeItem;
import com.huake.erp.print.doc.change.ChangeLine;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 采购变更单打印数据（2026-11-07）：本次变更相对上一版本改了什么（自动对比）、变更后的产品和费用。
 * 结构与销售变更单一致（根键同为 change，明细、产品、费用的行共用），只是对方是供货商。
 *
 * @param code        变更单号
 * @param date        变更日期
 * @param version     版本
 * @param baseVersion 上一版本
 * @param orderCode   采购订单编号
 * @param factoryNo   厂家单号
 * @param currency    币别
 * @param reason      变更理由
 * @param changeCount 变更项数
 * @param totalBefore 变更前总金额
 * @param total       变更后总金额
 * @param totalDiff   金额变化
 * @param delivery    交货日期
 * @param supplier    供货商
 * @param changes     变更明细
 * @param lines       变更后产品
 * @param charges     变更后费用
 * @author kian
 * @since 2026-11-07
 */
@PrintDoc(code = "PURCHASE_CHANGE_ORDER", key = "change")
public record PurchaseChangePrint(
        @PrintField(name = "变更单号", nameEn = "Change No.") String code,
        @PrintField(name = "变更日期", nameEn = "Change Date", type = FieldType.DATE) String date,
        @PrintField(name = "版本", nameEn = "Version") String version,
        @PrintField(name = "上一版本", nameEn = "Previous Version") String baseVersion,
        @PrintField(name = "订单编号", nameEn = "PO No.") String orderCode,
        @PrintField(name = "厂家单号", nameEn = "Supplier Ref.") String factoryNo,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "变更理由", nameEn = "Reason") String reason,
        @PrintField(name = "变更项数", nameEn = "Changes", type = FieldType.NUMBER) Integer changeCount,
        @PrintField(name = "变更前总金额", nameEn = "Amount Before", type = FieldType.MONEY) BigDecimal totalBefore,
        @PrintField(name = "变更后总金额", nameEn = "Amount After", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "金额变化", nameEn = "Difference", type = FieldType.MONEY) BigDecimal totalDiff,
        @PrintField(name = "交货日期", nameEn = "Delivery", type = FieldType.DATE) String delivery,
        @PrintGroup(name = "供货商", nameEn = "Supplier") PurchaseChangeSupplier supplier,
        @PrintList(name = "变更明细", nameEn = "Changes") List<ChangeItem> changes,
        @PrintList(name = "变更后产品", nameEn = "Products") List<ChangeLine> lines,
        @PrintList(name = "变更后费用", nameEn = "Charges") List<ChangeCharge> charges) {
}
