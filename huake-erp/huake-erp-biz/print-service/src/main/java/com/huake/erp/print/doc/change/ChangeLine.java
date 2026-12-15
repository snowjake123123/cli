package com.huake.erp.print.doc.change;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;

/**
 * 变更单（销售变更单、采购变更单共用）变更后的一行产品：赠品另起一行，单价、金额为 0，与订单打印一致。英文版取产品档案的英文，没有英文的单据（内销订单）与中文相同
 *
 * @param no            行号
 * @param image         缩略图
 * @param productCode   产品编码
 * @param productName   产品名称
 * @param productNameEn 产品名称（英文）
 * @param model         产品型号
 * @param modelEn       产品型号（英文）
 * @param spec          产品规格
 * @param specEn        产品规格（英文）
 * @param unit          计量单位
 * @param unitEn        计量单位（英文）
 * @param qty           产品数量
 * @param price         单价
 * @param amount        金额
 * @param remark        备注
 * @param change        变更标记（新增 / 修改；没变时为空）
 * @param changeEn      变更标记（英文）
 * @author kian
 * @since 2026-11-06
 */
public record ChangeLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "产品数量", nameEn = "Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "备注", nameEn = "Remarks") String remark,
        @PrintField(name = "变更标记", nameEn = "Change", en = true) String change,
        String changeEn) {

    /**
     * 换一个变更标记
     *
     * @param mark   变更标记（中文）
     * @param markEn 变更标记（英文）
     * @return 新的一行
     */
    public ChangeLine withChange(String mark, String markEn) {
        return new ChangeLine(no, image, productCode, productName, productNameEn, model, modelEn, spec, specEn, unit, unitEn,
                qty, price, amount, remark, mark, markEn);
    }

    /**
     * 产品里带的赠品另起的一行：行号换成 next，数量为赠品数量，单价、金额为 0
     *
     * @param next 行号
     * @param gift 赠品数量
     * @return 赠品行
     */
    public ChangeLine giftLine(int next, BigDecimal gift) {
        return new ChangeLine(next, image, productCode, productName, productNameEn, model, modelEn, spec, specEn, unit, unitEn,
                gift, BigDecimal.ZERO, BigDecimal.ZERO, remark, null, null);
    }
}
