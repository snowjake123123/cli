package com.huake.erp.print.doc.change;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 变更单（销售变更单、采购变更单共用）变更后的一项费用
 *
 * @param name     费用名称
 * @param nameEn   费用名称（英文；没填时同中文）
 * @param amount   金额
 * @param remark   备注
 * @param change   变更标记（新增 / 修改；没变时为空）
 * @param changeEn 变更标记（英文）
 * @author kian
 * @since 2026-11-06
 */
public record ChangeCharge(
        @PrintField(name = "费用名称", nameEn = "Charge", en = true) String name,
        String nameEn,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "变更标记", nameEn = "Change", en = true) String change,
        String changeEn) {

    /**
     * 换一个变更标记
     *
     * @param mark   变更标记（中文）
     * @param markEn 变更标记（英文）
     * @return 新的一项
     */
    public ChangeCharge withChange(String mark, String markEn) {
        return new ChangeCharge(name, nameEn, amount, remark, mark, markEn);
    }
}
