package com.huake.erp.print.doc.purchase;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 采购订单的打印数据（数据里的根键 purchase）。字段名按采购订单详情页的叫法；打印的是订单当前内容（不打印历史版本）。
 *
 * @param code          单据编号
 * @param date          单据日期
 * @param purchaseType  采购类型（出口采购、内销采购、库存采购、其他采购、合并采购）
 * @param factoryNo     厂家单号
 * @param currency      币别
 * @param dept          采购部门
 * @param deptEn        采购部门（英文；没填时同中文）
 * @param company       采购公司
 * @param companyEn     采购公司（英文；没填时同中文）
 * @param signPlace     签约地点
 * @param follower      跟单员
 * @param followerEn    跟单员（英文；没填时同中文）
 * @param saleOrderCode 销售单号
 * @param delivery      交货日期
 * @param payment       付款条件（含付款日期或账期，例如「按账期付款（账期 30 天）」）
 * @param tax           是否含税（是 / 否）
 * @param taxEn         是否含税（英文；没填时同中文）
 * @param productTotal  产品金额合计
 * @param chargeTotal   费用金额合计
 * @param total         订单金额
 * @param remark        订单备注
 * @param terms         订单条款
 * @param supplementTerms 补充条款
 * @param shippingMark  唛头（正唛、侧唛描述）
 * @param supplier      供货商
 * @param receiver      收货信息
 * @param lines         产品信息
 * @param charges       费用信息
 * @author kian
 * @since 2026-11-04
 */
@PrintDoc(code = "PURCHASE_ORDER", key = "purchase")
public record PurchaseOrderPrint(
        @PrintField(name = "单据编号", nameEn = "PO No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "采购类型", nameEn = "Purchase Type") String purchaseType,
        @PrintField(name = "厂家单号", nameEn = "Supplier Ref.") String factoryNo,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "采购部门", nameEn = "Department", en = true) String dept,
        String deptEn,
        @PrintField(name = "采购公司", nameEn = "Buyer Company", en = true) String company,
        String companyEn,
        @PrintField(name = "签约地点", nameEn = "Signed at") String signPlace,
        @PrintField(name = "跟单员", nameEn = "Merchandiser", en = true) String follower,
        String followerEn,
        @PrintField(name = "销售单号", nameEn = "Sales Order No.") String saleOrderCode,
        @PrintField(name = "交货日期", nameEn = "Delivery Date", type = FieldType.DATE) String delivery,
        @PrintField(name = "付款条件", nameEn = "Payment Terms") String payment,
        @PrintField(name = "是否含税", nameEn = "Tax Included", en = true) String tax,
        String taxEn,
        @PrintField(name = "产品金额合计", nameEn = "Goods Amount", type = FieldType.MONEY) BigDecimal productTotal,
        @PrintField(name = "费用金额合计", nameEn = "Charges", type = FieldType.MONEY) BigDecimal chargeTotal,
        @PrintField(name = "订单金额", nameEn = "Total Amount", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "订单备注", nameEn = "Remarks") String remark,
        @PrintField(name = "订单条款", nameEn = "Terms & Conditions") String terms,
        @PrintField(name = "补充条款", nameEn = "Supplementary Terms") String supplementTerms,
        @PrintField(name = "唛头", nameEn = "Shipping Mark") String shippingMark,
        @PrintGroup(name = "供货商", nameEn = "Supplier") PurchaseOrderSupplier supplier,
        @PrintGroup(name = "收货信息", nameEn = "Ship To") PurchaseOrderReceiver receiver,
        @PrintList(name = "产品信息", nameEn = "Products") List<PurchaseOrderLine> lines,
        @PrintList(name = "费用信息", nameEn = "Charges") List<PurchaseOrderCharge> charges) {
}
