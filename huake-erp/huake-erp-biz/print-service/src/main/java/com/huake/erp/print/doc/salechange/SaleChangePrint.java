package com.huake.erp.print.doc.salechange;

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
 * 销售变更单的打印数据（2026-11-06）：变更单是出口订单或内销订单的一个新版本。
 * 打印的是「这次改了什么」（与上一版本逐项对比，见 {@link SaleChangePrintLoader}）和变更后的产品、费用，用来给客户、内部确认变更。
 * 旧版打印没有这张单据，内容是新定的。
 *
 * @param code            变更单号
 * @param date            变更日期
 * @param version         版本（例如 V2）
 * @param baseVersion     对比的上一版本（例如 V1；第一个版本时与本版本相同）
 * @param orderType       订单类型（出口订单 / 内销订单）
 * @param orderTypeEn     订单类型（英文）
 * @param orderCode       订单编号
 * @param customerOrderNo 客户订单号
 * @param currency        币别
 * @param reason          变更理由
 * @param changeCount     变更项数
 * @param totalBefore     变更前订单总金额
 * @param total           变更后订单总金额
 * @param totalDiff       金额变化（变更后 - 变更前）
 * @param delivery        交货日期（变更后）
 * @param deliveryEn      交货日期（变更后，英文）
 * @param customer        客户
 * @param changes         变更明细
 * @param lines           变更后产品
 * @param charges         变更后费用
 * @author kian
 * @since 2026-11-06
 */
@PrintDoc(code = "SALE_CHANGE_ORDER", key = "change")
public record SaleChangePrint(
        @PrintField(name = "变更单号", nameEn = "Change No.") String code,
        @PrintField(name = "变更日期", nameEn = "Change Date", type = FieldType.DATE) String date,
        @PrintField(name = "版本", nameEn = "Version") String version,
        @PrintField(name = "上一版本", nameEn = "Previous Version") String baseVersion,
        @PrintField(name = "订单类型", nameEn = "Order Type", en = true) String orderType,
        String orderTypeEn,
        @PrintField(name = "订单编号", nameEn = "Order No.") String orderCode,
        @PrintField(name = "客户订单号", nameEn = "Customer PO") String customerOrderNo,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "变更理由", nameEn = "Reason") String reason,
        @PrintField(name = "变更项数", nameEn = "Changes", type = FieldType.NUMBER) Integer changeCount,
        @PrintField(name = "变更前总金额", nameEn = "Amount Before", type = FieldType.MONEY) BigDecimal totalBefore,
        @PrintField(name = "变更后总金额", nameEn = "Amount After", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "金额变化", nameEn = "Difference", type = FieldType.MONEY) BigDecimal totalDiff,
        @PrintField(name = "交货日期", nameEn = "Delivery", en = true) String delivery,
        String deliveryEn,
        @PrintGroup(name = "客户", nameEn = "Buyer") SaleChangeCustomer customer,
        @PrintList(name = "变更明细", nameEn = "Changes") List<ChangeItem> changes,
        @PrintList(name = "变更后产品", nameEn = "Products") List<ChangeLine> lines,
        @PrintList(name = "变更后费用", nameEn = "Charges") List<ChangeCharge> charges) {
}
