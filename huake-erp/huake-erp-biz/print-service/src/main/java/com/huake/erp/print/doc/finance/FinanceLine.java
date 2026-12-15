package com.huake.erp.print.doc.finance;

import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 财务单据的一行明细（各单据共用，没有的项为空）：报销费用、差旅行程、关联订单、还款记录、开票行……
 *
 * @param no      行号
 * @param date    日期（开始）
 * @param endDate 结束日期
 * @param item    项目（费用名称、行程事由、开票品名……）
 * @param itemEn  项目（英文；没填时同中文）
 * @param detail  说明（用途、制单人……）
 * @param from    出发地
 * @param to      到达地
 * @param refType 关联单据类型
 * @param refCode 关联单据编号
 * @param qty     数量 / 天数
 * @param unit    单位
 * @param unitEn  单位（英文；没填时同中文）
 * @param price   单价
 * @param amount  金额
 * @param taxRate 税率
 * @param tax     税额
 * @param total   合计（价税合计、订单金额、借款金额……）
 * @param balance 余额
 * @param remark  备注
 * @author kian
 * @since 2026-11-07
 */
public record FinanceLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "日期", nameEn = "Date", type = FieldType.DATE) String date,
        @PrintField(name = "结束日期", nameEn = "End Date", type = FieldType.DATE) String endDate,
        @PrintField(name = "项目", nameEn = "Item", en = true) String item,
        String itemEn,
        @PrintField(name = "说明", nameEn = "Description") String detail,
        @PrintField(name = "出发地", nameEn = "From") String from,
        @PrintField(name = "到达地", nameEn = "To") String to,
        @PrintField(name = "关联单据类型", nameEn = "Ref. Type") String refType,
        @PrintField(name = "关联单据编号", nameEn = "Ref. No.") String refCode,
        @PrintField(name = "数量", nameEn = "Qty", type = FieldType.NUMBER) BigDecimal qty,
        @PrintField(name = "单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "税率", nameEn = "Tax Rate") String taxRate,
        @PrintField(name = "税额", nameEn = "Tax", type = FieldType.MONEY, sum = true) BigDecimal tax,
        @PrintField(name = "合计", nameEn = "Total", type = FieldType.MONEY, sum = true) BigDecimal total,
        @PrintField(name = "余额", nameEn = "Balance", type = FieldType.MONEY) BigDecimal balance,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {

    /**
     * 只有中文的一行：英文由 {@link FinanceLoader#english} 补上
     *
     * @param no      行号
     * @param date    日期
     * @param endDate 结束日期
     * @param item    项目
     * @param detail  说明
     * @param from    出发地
     * @param to      到达地
     * @param refType 关联单据类型
     * @param refCode 关联单据编号
     * @param qty     数量
     * @param unit    单位
     * @param price   单价
     * @param amount  金额
     * @param taxRate 税率
     * @param tax     税额
     * @param total   合计
     * @param balance 余额
     * @param remark  备注
     */
    @SuppressWarnings("java:S107")
    public FinanceLine(Integer no, String date, String endDate, String item, String detail, String from, String to, String refType, String refCode,
                       BigDecimal qty, String unit, BigDecimal price, BigDecimal amount, String taxRate, BigDecimal tax, BigDecimal total,
                       BigDecimal balance, String remark) {
        this(no, date, endDate, item, item, detail, from, to, refType, refCode, qty, unit, unit, price, amount, taxRate, tax, total, balance, remark);
    }

    /**
     * 补上英文（项目按下拉资料、单位按计量单位的英文名；没填时同中文）
     *
     * @param dict  中文名 → 英文名（下拉资料）
     * @param units 计量单位中文名 → 英文名
     * @return 新的一行
     */
    public FinanceLine english(Map<String, String> dict, Map<String, String> units) {
        return new FinanceLine(no, date, endDate, item, PrintText.en(item, dict.get(item)), detail, from, to, refType, refCode, qty,
                unit, PrintText.en(unit, units.get(unit)), price, amount, taxRate, tax, total, balance, remark);
    }

    /**
     * 只有项目、关联单据、金额的简单一行
     *
     * @param no      行号
     * @param date    日期
     * @param item    项目
     * @param detail  说明
     * @param refType 关联单据类型
     * @param refCode 关联单据编号
     * @param amount  金额
     * @param total   合计
     * @param remark  备注
     * @return 一行
     */
    public static FinanceLine simple(int no, String date, String item, String detail, String refType, String refCode, BigDecimal amount,
                                     BigDecimal total, String remark) {
        return new FinanceLine(no, date, null, item, detail, null, null, refType, refCode, null, null, null, amount, null, null, total, null, remark);
    }
}
