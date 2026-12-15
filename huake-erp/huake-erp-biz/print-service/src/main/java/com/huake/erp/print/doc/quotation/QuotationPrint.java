package com.huake.erp.print.doc.quotation;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;

/**
 * 销售报价单的打印数据（数据里的根键 quote）。字段名按报价单详情页的叫法；有英文版的字段同时给中文和英文（xxxEn）。
 *
 * @param code              单据编号
 * @param date              单据日期
 * @param quoteType         报价类型（内销报价 / 出口报价）
 * @param quoteTypeEn       报价类型的英文
 * @param customerOrderNo   客户订单号
 * @param validity          报价有效期
 * @param currency          币别
 * @param payment           结算方式
 * @param paymentEn         结算方式的英文
 * @param paymentAbbr 结算方式缩写（基础资料里的缩写，例如 T/T）
 * @param tradeTerm         贸易术语
 * @param shippingType      运输方式
 * @param shippingTypeEn    运输方式的英文
 * @param delivery          交货日期（指定日期，或「预付款 / 全款到账后 N 天」）
 * @param deliveryEn        交货日期的英文
 * @param countryOfOrigin   原产国
 * @param countryOfOriginEn 原产国的英文
 * @param placeOfOrigin     原产地
 * @param portOfLoading     装运港口
 * @param portOfLoadingEn   装运港口的英文
 * @param destination       目的国
 * @param destinationEn     目的国的英文
 * @param portOfDischarge   目的港口
 * @param portOfDischargeEn 目的港口的英文
 * @param inquiryNo         询价单号
 * @param quoter            报价人
 * @param quoterEn          报价人的英文名
 * @param quoteDept         报价部门
 * @param quoteDeptEn       报价部门（英文；没填时同中文）
 * @param quoteUnit         报价单位
 * @param quoteUnitEn       报价单位（英文；没填时同中文）
 * @param tax               是否含税（是 / 否）
 * @param taxEn             是否含税的英文
 * @param productTotal      产品金额合计
 * @param chargeTotal       费用金额合计
 * @param total             订单总金额
 * @param remark            订单备注
 * @param customer          客户
 * @param lines             产品信息
 * @param charges           费用信息
 * @author kian
 * @since 2026-11-04
 */
@PrintDoc(code = "SALES_QUOTATION_SHEET", key = "quote")
public record QuotationPrint(
        @PrintField(name = "单据编号", nameEn = "Quotation No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "报价类型", nameEn = "Type", en = true) String quoteType,
        String quoteTypeEn,
        @PrintField(name = "客户订单号", nameEn = "Customer PO") String customerOrderNo,
        @PrintField(name = "报价有效期", nameEn = "Valid Until", type = FieldType.DATE) String validity,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "结算方式", nameEn = "Payment", en = true) String payment,
        String paymentEn,
        @PrintField(name = "结算方式缩写", nameEn = "Payment Abbr.") String paymentAbbr,
        @PrintField(name = "贸易术语", nameEn = "Trade Terms") String tradeTerm,
        @PrintField(name = "运输方式", nameEn = "Shipping", en = true) String shippingType,
        String shippingTypeEn,
        @PrintField(name = "交货日期", nameEn = "Delivery", en = true) String delivery,
        String deliveryEn,
        @PrintField(name = "原产国", nameEn = "Country of Origin", en = true) String countryOfOrigin,
        String countryOfOriginEn,
        @PrintField(name = "原产地", nameEn = "Place of Origin") String placeOfOrigin,
        @PrintField(name = "装运港口", nameEn = "Port of Loading", en = true) String portOfLoading,
        String portOfLoadingEn,
        @PrintField(name = "目的国", nameEn = "Destination", en = true) String destination,
        String destinationEn,
        @PrintField(name = "目的港口", nameEn = "Port of Discharge", en = true) String portOfDischarge,
        String portOfDischargeEn,
        @PrintField(name = "询价单号", nameEn = "Inquiry No.") String inquiryNo,
        @PrintField(name = "报价人", nameEn = "Quoted by", en = true) String quoter,
        String quoterEn,
        @PrintField(name = "报价部门", nameEn = "Department", en = true) String quoteDept,
        String quoteDeptEn,
        @PrintField(name = "报价单位", nameEn = "Quoting Company", en = true) String quoteUnit,
        String quoteUnitEn,
        @PrintField(name = "是否含税", nameEn = "Tax Included", en = true) String tax,
        String taxEn,
        @PrintField(name = "产品金额合计", nameEn = "Goods Amount", type = FieldType.MONEY) BigDecimal productTotal,
        @PrintField(name = "费用金额合计", nameEn = "Charges", type = FieldType.MONEY) BigDecimal chargeTotal,
        @PrintField(name = "订单总金额", nameEn = "Total Amount", type = FieldType.MONEY) BigDecimal total,
        @PrintField(name = "订单备注", nameEn = "Remarks") String remark,
        @PrintGroup(name = "客户", nameEn = "Buyer") QuotationCustomer customer,
        @PrintList(name = "产品信息", nameEn = "Products") List<QuotationLine> lines,
        @PrintList(name = "费用信息", nameEn = "Charges") List<QuotationCharge> charges) {
}
