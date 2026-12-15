package com.huake.erp.print.doc.finance;

import java.math.BigDecimal;
import java.util.List;

/**
 * 组装 {@link FinanceBillPrint}：各财务单据只设自己有的项，其余为空
 *
 * @author kian
 * @since 2026-11-07
 */
public final class FinanceBuilder {

    private String code;
    private String date;
    private String kind;
    private String applicant;
    private String dept;
    private String partner;
    private String currency;
    private BigDecimal amount;
    private BigDecimal amountLocal;
    private BigDecimal payable;
    private BigDecimal writeOff;
    private BigDecimal balance;
    private String settlement;
    private String payeeName;
    private String payeeAccount;
    private String payeeBank;
    private String payerName;
    private String payerAccount;
    private String payerBank;
    private String expectDate;
    private String payDate;
    private String reason;
    private String remark;
    private String sourceCode;
    private String invoiceTitle;
    private String taxNo;
    private String invoiceBank;
    private String invoiceAccount;
    private String invoiceAddress;
    private String invoicePhone;

    /**
     * @param v code
     * @return this
     */
    public FinanceBuilder code(String v) {
        this.code = v;
        return this;
    }

    /**
     * @param v date
     * @return this
     */
    public FinanceBuilder date(String v) {
        this.date = v;
        return this;
    }

    /**
     * @param v kind
     * @return this
     */
    public FinanceBuilder kind(String v) {
        this.kind = v;
        return this;
    }

    /**
     * @param v applicant
     * @return this
     */
    public FinanceBuilder applicant(String v) {
        this.applicant = v;
        return this;
    }

    /**
     * @param v dept
     * @return this
     */
    public FinanceBuilder dept(String v) {
        this.dept = v;
        return this;
    }

    /**
     * @param v partner
     * @return this
     */
    public FinanceBuilder partner(String v) {
        this.partner = v;
        return this;
    }

    /**
     * @param v currency
     * @return this
     */
    public FinanceBuilder currency(String v) {
        this.currency = v;
        return this;
    }

    /**
     * @param v amount
     * @return this
     */
    public FinanceBuilder amount(BigDecimal v) {
        this.amount = v;
        return this;
    }

    /**
     * @param v amountLocal
     * @return this
     */
    public FinanceBuilder amountLocal(BigDecimal v) {
        this.amountLocal = v;
        return this;
    }

    /**
     * @param v payable
     * @return this
     */
    public FinanceBuilder payable(BigDecimal v) {
        this.payable = v;
        return this;
    }

    /**
     * @param v writeOff
     * @return this
     */
    public FinanceBuilder writeOff(BigDecimal v) {
        this.writeOff = v;
        return this;
    }

    /**
     * @param v balance
     * @return this
     */
    public FinanceBuilder balance(BigDecimal v) {
        this.balance = v;
        return this;
    }

    /**
     * @param v settlement
     * @return this
     */
    public FinanceBuilder settlement(String v) {
        this.settlement = v;
        return this;
    }

    /**
     * @param v payeeName
     * @return this
     */
    public FinanceBuilder payeeName(String v) {
        this.payeeName = v;
        return this;
    }

    /**
     * @param v payeeAccount
     * @return this
     */
    public FinanceBuilder payeeAccount(String v) {
        this.payeeAccount = v;
        return this;
    }

    /**
     * @param v payeeBank
     * @return this
     */
    public FinanceBuilder payeeBank(String v) {
        this.payeeBank = v;
        return this;
    }

    /**
     * @param v payerName
     * @return this
     */
    public FinanceBuilder payerName(String v) {
        this.payerName = v;
        return this;
    }

    /**
     * @param v payerAccount
     * @return this
     */
    public FinanceBuilder payerAccount(String v) {
        this.payerAccount = v;
        return this;
    }

    /**
     * @param v payerBank
     * @return this
     */
    public FinanceBuilder payerBank(String v) {
        this.payerBank = v;
        return this;
    }

    /**
     * @param v expectDate
     * @return this
     */
    public FinanceBuilder expectDate(String v) {
        this.expectDate = v;
        return this;
    }

    /**
     * @param v payDate
     * @return this
     */
    public FinanceBuilder payDate(String v) {
        this.payDate = v;
        return this;
    }

    /**
     * @param v reason
     * @return this
     */
    public FinanceBuilder reason(String v) {
        this.reason = v;
        return this;
    }

    /**
     * @param v remark
     * @return this
     */
    public FinanceBuilder remark(String v) {
        this.remark = v;
        return this;
    }

    /**
     * @param v sourceCode
     * @return this
     */
    public FinanceBuilder sourceCode(String v) {
        this.sourceCode = v;
        return this;
    }

    /**
     * @param v invoiceTitle
     * @return this
     */
    public FinanceBuilder invoiceTitle(String v) {
        this.invoiceTitle = v;
        return this;
    }

    /**
     * @param v taxNo
     * @return this
     */
    public FinanceBuilder taxNo(String v) {
        this.taxNo = v;
        return this;
    }

    /**
     * @param v invoiceBank
     * @return this
     */
    public FinanceBuilder invoiceBank(String v) {
        this.invoiceBank = v;
        return this;
    }

    /**
     * @param v invoiceAccount
     * @return this
     */
    public FinanceBuilder invoiceAccount(String v) {
        this.invoiceAccount = v;
        return this;
    }

    /**
     * @param v invoiceAddress
     * @return this
     */
    public FinanceBuilder invoiceAddress(String v) {
        this.invoiceAddress = v;
        return this;
    }

    /**
     * @param v invoicePhone
     * @return this
     */
    public FinanceBuilder invoicePhone(String v) {
        this.invoicePhone = v;
        return this;
    }

    /**
     * @param lines 明细
     * @return 打印数据
     */
    public FinanceBillPrint build(List<FinanceLine> lines) {
        return new FinanceBillPrint(
                code, date, kind, kind, applicant, applicant, dept, dept, partner, currency, amount, amountLocal, payable, writeOff, balance,
                settlement, settlement, payeeName, payeeAccount, payeeBank, payerName, payerAccount, payerBank, expectDate, payDate,
                reason, remark, sourceCode, invoiceTitle, taxNo, invoiceBank, invoiceAccount, invoiceAddress, invoicePhone,
                lines);
    }
}
