package com.huake.erp.print.doc.finance;

import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintList;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 财务单据共用的打印数据（2026-11-07）：费用 / 差旅报销、借款、还款、付款申请、付款、收款、其他付款、开票申请、开票通知
 * 用同一套字段，一张单据没有的项为空。不标 @PrintDoc：单据编码由各自的取数器给出（{@link FinanceLoader#docKey()}），根键都是 fin。
 * 审批记录、制单人、公司信息走共用部分（approvals、preparer、org）。
 *
 * @param code           单据编号
 * @param date           单据日期
 * @param kind           单据类别（例如费用项目、收支项目）
 * @param kindEn         单据类别（英文；没填时同中文）
 * @param applicant      申请人 / 经办人
 * @param applicantEn    申请人 / 经办人（英文；没填时同中文）
 * @param dept           部门
 * @param deptEn         部门（英文；没填时同中文）
 * @param partner        往来单位（客户 / 供货商 / 业务伙伴）
 * @param currency       币别
 * @param amount         金额（报销合计、借款金额、申请总额、付款总额、到账金额、开票总额……）
 * @param amountLocal    本位币金额 / 实付金额
 * @param payable        应付金额
 * @param writeOff       冲销借款
 * @param balance        余额（借款余额等）
 * @param settlement     结算方式
 * @param settlementEn   结算方式（英文；没填时同中文）
 * @param payeeName      收款账户名
 * @param payeeAccount   收款账号
 * @param payeeBank      收款开户行
 * @param payerName      付款账户名
 * @param payerAccount   付款账号
 * @param payerBank      付款银行
 * @param expectDate     期望付款日期
 * @param payDate        付款 / 到账日期
 * @param reason         事由 / 用途
 * @param remark         备注
 * @param sourceCode     源单编号
 * @param invoiceTitle   开票名称
 * @param taxNo          纳税人识别号
 * @param invoiceBank    开票开户行
 * @param invoiceAccount 开票银行账号
 * @param invoiceAddress 开票地址
 * @param invoicePhone   开票电话
 * @param lines          明细
 * @author kian
 * @since 2026-11-07
 */
public record FinanceBillPrint(
        @PrintField(name = "单据编号", nameEn = "No.") String code,
        @PrintField(name = "单据日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "类别", nameEn = "Category", en = true) String kind,
        String kindEn,
        @PrintField(name = "申请人", nameEn = "Applicant", en = true) String applicant,
        String applicantEn,
        @PrintField(name = "部门", nameEn = "Department", en = true) String dept,
        String deptEn,
        @PrintField(name = "往来单位", nameEn = "Partner") String partner,
        @PrintField(name = "币别", nameEn = "Currency") String currency,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY) BigDecimal amount,
        @PrintField(name = "本位币 / 实付金额", nameEn = "Local Amount", type = FieldType.MONEY) BigDecimal amountLocal,
        @PrintField(name = "应付金额", nameEn = "Payable", type = FieldType.MONEY) BigDecimal payable,
        @PrintField(name = "冲销借款", nameEn = "Loan Offset", type = FieldType.MONEY) BigDecimal writeOff,
        @PrintField(name = "余额", nameEn = "Balance", type = FieldType.MONEY) BigDecimal balance,
        @PrintField(name = "结算方式", nameEn = "Payment Method", en = true) String settlement,
        String settlementEn,
        @PrintField(name = "收款账户名", nameEn = "Payee") String payeeName,
        @PrintField(name = "收款账号", nameEn = "Payee Account") String payeeAccount,
        @PrintField(name = "收款开户行", nameEn = "Payee Bank") String payeeBank,
        @PrintField(name = "付款账户名", nameEn = "Payer") String payerName,
        @PrintField(name = "付款账号", nameEn = "Payer Account") String payerAccount,
        @PrintField(name = "付款银行", nameEn = "Payer Bank") String payerBank,
        @PrintField(name = "期望付款日期", nameEn = "Expected Date", type = FieldType.DATE) String expectDate,
        @PrintField(name = "付款 / 到账日期", nameEn = "Paid Date", type = FieldType.DATE) String payDate,
        @PrintField(name = "事由", nameEn = "Purpose") String reason,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "源单编号", nameEn = "Source No.") String sourceCode,
        @PrintField(name = "开票名称", nameEn = "Invoice Title") String invoiceTitle,
        @PrintField(name = "纳税人识别号", nameEn = "Tax ID") String taxNo,
        @PrintField(name = "开票开户行", nameEn = "Invoice Bank") String invoiceBank,
        @PrintField(name = "开票银行账号", nameEn = "Invoice Account") String invoiceAccount,
        @PrintField(name = "开票地址", nameEn = "Invoice Address") String invoiceAddress,
        @PrintField(name = "开票电话", nameEn = "Invoice Tel") String invoicePhone,
        @PrintList(name = "明细", nameEn = "Items") List<FinanceLine> lines) {

    /**
     * 补上英文：类别、结算方式按下拉资料，申请人按用户英文名，部门按部门英文名（没填时同中文）
     *
     * @param users    姓名 → 英文名
     * @param depts    部门名称 → 英文名
     * @param dict     中文名 → 英文名（下拉资料）
     * @param newLines 带英文的明细
     * @return 新的打印数据
     */
    public FinanceBillPrint english(Map<String, String> users, Map<String, String> depts, Map<String, String> dict, List<FinanceLine> newLines) {
        return new FinanceBillPrint(code, date, kind, PrintText.en(kind, dict.get(kind)), applicant, PrintText.en(applicant,
                users.get(applicant)), dept, PrintText.en(dept, depts.get(dept)), partner, currency, amount, amountLocal, payable,
                writeOff, balance, settlement, PrintText.en(settlement, dict.get(settlement)), payeeName, payeeAccount, payeeBank,
                payerName, payerAccount, payerBank, expectDate, payDate, reason, remark, sourceCode, invoiceTitle, taxNo, invoiceBank,
                invoiceAccount, invoiceAddress, invoicePhone, newLines);
    }
}
