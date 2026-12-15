package com.huake.erp.print.doc.inquiry;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintDoc;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;
import com.huake.erp.print.schema.PrintList;

import java.util.List;

/**
 * 销售询价单的打印数据（数据里的根键 inquiry）：给客户的报价表。打印哪些产品、哪些报价由用户打印前在弹窗里勾选（打印参数）。
 *
 * @param code       单据编号
 * @param date       单据日期
 * @param validity   报价有效期
 * @param currency   币别
 * @param payment    结汇方式（简写）
 * @param paymentEn  结汇方式（英文；没填时同中文）
 * @param delivery   交货日期（指定日期，或「预付款 / 全款到账后 N 天」）
 * @param deliveryEn 交货日期（英文）
 * @param customer   客户
 * @param lines      报价明细（一个产品多条报价时每条一行，产品信息每行都带，同一产品行号相同）
 * @author kian
 * @since 2026-11-05
 */
@PrintDoc(code = "INQ_SALE_INQUIRY", key = "inquiry")
public record SalesInquiryPrint(
        @PrintField(name = "单据编号", nameEn = "Quotation No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "报价有效期", nameEn = "Valid Until", type = FieldType.DATE) String validity,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "结汇方式", nameEn = "Payment", en = true) String payment,
        String paymentEn,
        @PrintField(name = "交货日期", nameEn = "Delivery", en = true) String delivery,
        String deliveryEn,
        @PrintGroup(name = "客户", nameEn = "Customer") SalesInquiryCustomer customer,
        @PrintList(name = "报价明细", nameEn = "Quotations") List<SalesInquiryLine> lines) {
}
