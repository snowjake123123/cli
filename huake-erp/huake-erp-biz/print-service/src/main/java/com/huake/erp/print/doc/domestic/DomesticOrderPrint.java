package com.huake.erp.print.doc.domestic;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 内销订单的打印数据（数据里的根键 order）。字段名按内销订单详情页的叫法；内销单据只用中文，没有英文版字段。
 *
 * @param code            单据编号
 * @param date            单据日期
 * @param saleType        销售类型（样品订单、新签订单、复购订单、赠品订单）
 * @param customerOrderNo 客户订单号
 * @param validity        订单有效期
 * @param middleman       中间商
 * @param currency        币别
 * @param shipmentDate    出运日期
 * @param shippingType    运输方式
 * @param shippingTypeEn  运输方式（英文；没填时同中文）
 * @param contractPlace   签约地点
 * @param saleDept        销售部门
 * @param saleDeptEn      销售部门（英文；没填时同中文）
 * @param saleCompany     销售公司
 * @param saleCompanyEn   销售公司（英文；没填时同中文）
 * @param follower        跟单员
 * @param followerEn      跟单员（英文；没填时同中文）
 * @param delivery        交货日期（指定日期，或「预付款 / 全款到账后 N 天」）
 * @param deliveryEn      交货日期（英文；没填时同中文）
 * @param payment         结算方式（各收款计划的结算方式，用顿号连起来）
 * @param paymentEn       结算方式（英文；没填时同中文）
 * @param invoice         是否开票（是 / 否）
 * @param invoiceEn       是否开票（英文；没填时同中文）
 * @param tax             是否含税（是 / 否）
 * @param taxEn           是否含税（英文；没填时同中文）
 * @param productTotal    产品金额合计
 * @param chargeTotal     费用金额合计
 * @param total           订单总金额
 * @param remark          订单备注
 * @param terms           订单条款（订单条款 + 补充条款）
 * @param shippingMark    唛头（正唛、侧唛描述）
 * @param customer        客户
 * @param lines           产品信息
 * @param charges         费用信息
 * @author kian
 * @since 2026-11-04
 */
@PrintDoc(code = "DOMESTIC_ORDERS", key = "order")
public record DomesticOrderPrint(
        @PrintField(name = "单据编号", nameEn = "Order No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "销售类型", nameEn = "Sale Type") String saleType,
        @PrintField(name = "客户订单号", nameEn = "Customer PO") String customerOrderNo,
        @PrintField(name = "订单有效期", nameEn = "Valid Until", type = FieldType.DATE) String validity,
        @PrintField(name = "中间商", nameEn = "Middleman") String middleman,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "出运日期", nameEn = "Shipment Date", type = FieldType.DATE) String shipmentDate,
        @PrintField(name = "运输方式", nameEn = "Shipping", en = true) String shippingType,
        String shippingTypeEn,
        @PrintField(name = "签约地点", nameEn = "Signed at") String contractPlace,
        @PrintField(name = "销售部门", nameEn = "Sales Department", en = true) String saleDept,
        String saleDeptEn,
        @PrintField(name = "销售公司", nameEn = "Sales Company", en = true) String saleCompany,
        String saleCompanyEn,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "交货日期", nameEn = "Delivery", en = true) String delivery,
        String deliveryEn,
        @PrintField(name = "结算方式", nameEn = "Payment", en = true) String payment,
        String paymentEn,
        @PrintField(name = "是否开票", nameEn = "Invoice", en = true) String invoice,
        String invoiceEn,
        @PrintField(name = "是否含税", nameEn = "Tax Included", en = true) String tax,
        String taxEn,
        @PrintField(name = "产品金额合计", nameEn = "Goods Amount", type = FieldType.MONEY) BigDecimal productTotal,
        @PrintField(name = "费用金额合计", nameEn = "Charges", type = FieldType.MONEY) BigDecimal chargeTotal,
        @PrintField(name = "订单总金额", nameEn = "Total Amount", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "订单备注", nameEn = "Remarks") String remark,
        @PrintField(name = "订单条款", nameEn = "Terms & Conditions") String terms,
        @PrintField(name = "唛头", nameEn = "Shipping Mark") String shippingMark,
        @PrintGroup(name = "客户", nameEn = "Buyer") DomesticOrderCustomer customer,
        @PrintList(name = "产品信息", nameEn = "Products") List<DomesticOrderLine> lines,
        @PrintList(name = "费用信息", nameEn = "Charges") List<DomesticOrderCharge> charges) {
}
