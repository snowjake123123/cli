package com.huake.erp.print.doc.exportorder;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 出口订单的打印数据（数据里的根键 order）。有英文版的字段同时给中文和英文（xxxEn），模板里每个字段自己选用哪个。
 *
 * @param code            单号
 * @param date            单据日期
 * @param customerOrderNo 客户订单号
 * @param quotationNo 报价单号（由报价单生成的订单）
 * @param validity        订单有效期
 * @param tradeTerm       贸易术语
 * @param currency        币种
 * @param payment         付款方式（按收款计划拼成文字）
 * @param paymentEn       付款方式的英文
 * @param paymentTerms    付款条款：订单上维护的付款释义；没维护时同付款方式（按收款计划）
 * @param paymentTermsEn  付款条款的英文：付款释义的英文译文；没维护时同付款方式的英文
 * @param delivery        交期（指定日期，或「预付款 / 全款到账后 N 天」）
 * @param deliveryEn      交期的英文
 * @param shipmentDate    装运日期
 * @param portOfLoading   装运港
 * @param portOfLoadingEn 装运港（英文；英文没填时同中文）
 * @param portOfDischarge 目的港
 * @param portOfDischargeEn 目的港（英文；英文没填时同中文）
 * @param destination     目的国
 * @param destinationEn   目的国（英文；英文没填时同中文）
 * @param shippingType    运输方式
 * @param shippingTypeEn  运输方式（英文；英文没填时同中文）
 * @param contractPlace   签约地点
 * @param productTotal    产品金额
 * @param chargeTotal     费用金额
 * @param total           订单金额
 * @param remark          备注
 * @param terms           条款（订单条款 + 补充条款）
 * @param shippingMark    唛头（正唛、侧唛描述）
 * @param customer        客户
 * @param lines           产品列表
 * @param charges         费用列表
 * @author kian
 * @since 2026-11-02
 */
@PrintDoc(code = "EXPORT_ORDERS", key = "order")
public record ExportOrderPrint(
        @PrintField(name = "单据编号", nameEn = "PI No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "客户订单号", nameEn = "Customer PO") String customerOrderNo,
        @PrintField(name = "报价单号", nameEn = "Quotation No.") String quotationNo,
        @PrintField(name = "订单有效期", nameEn = "Valid Until", type = FieldType.DATE) String validity,
        @PrintField(name = "贸易术语", nameEn = "Trade Terms") String tradeTerm,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "付款方式", nameEn = "Payment", en = true) String payment,
        String paymentEn,
        @PrintField(name = "付款条款", nameEn = "Payment Terms", en = true) String paymentTerms,
        String paymentTermsEn,
        @PrintField(name = "交货日期", nameEn = "Delivery", en = true) String delivery,
        String deliveryEn,
        @PrintField(name = "装运日期", nameEn = "Shipment Date", type = FieldType.DATE) String shipmentDate,
        @PrintField(name = "装运港口", nameEn = "Port of Loading", en = true) String portOfLoading,
        String portOfLoadingEn,
        @PrintField(name = "目的港口", nameEn = "Port of Discharge", en = true) String portOfDischarge,
        String portOfDischargeEn,
        @PrintField(name = "目的国", nameEn = "Destination", en = true) String destination,
        String destinationEn,
        @PrintField(name = "运输方式", nameEn = "Shipping", en = true) String shippingType,
        String shippingTypeEn,
        @PrintField(name = "签约地点", nameEn = "Signed at") String contractPlace,
        @PrintField(name = "产品金额合计", nameEn = "Goods Amount", type = FieldType.MONEY) BigDecimal productTotal,
        @PrintField(name = "费用金额合计", nameEn = "Charges", type = FieldType.MONEY) BigDecimal chargeTotal,
        @PrintField(name = "订单总金额", nameEn = "Total Amount", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "订单备注", nameEn = "Remarks") String remark,
        @PrintField(name = "订单条款", nameEn = "Terms & Conditions") String terms,
        @PrintField(name = "唛头", nameEn = "Shipping Mark") String shippingMark,
        @PrintGroup(name = "客户", nameEn = "Buyer") ExportOrderCustomer customer,
        @PrintList(name = "产品列表", nameEn = "Products") List<ExportOrderLine> lines,
        @PrintList(name = "费用列表", nameEn = "Charges") List<ExportOrderCharge> charges) {
}
