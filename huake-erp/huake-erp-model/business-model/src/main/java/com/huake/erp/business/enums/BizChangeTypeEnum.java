package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 订单变更场景枚举
 *
 * @author kimi
 * @since 2026-02-27
 */
@Getter
@AllArgsConstructor
public enum BizChangeTypeEnum {
    ADD_PD(1, "增加产品"),
    DEL_PD(2, "删除产品"),
    ADD_PD_NUM(3, "增加采购数量"),
    DEC_PD_NUM(4, "减少采购数量"),
    CHANGE_PD_PRICE(5, "修改产品单价"),
    CHANGE_PD_PACKAGE(6, "修改产品包装方式"),
    CHANGE_CURRENCY(7, "修改币别"),
    ADD_GIVE_PD(8, "增加赠品"),
    DEL_GIVE_PD(9, "删除赠品"),
    CHANGE_FEE(10, "费用变更");


    public static final List<Integer> CHANGE_ORDER_AMOUNT_LIST = List.of(
            ADD_PD.getType(),
            DEL_PD.getType(),
            ADD_PD_NUM.getType(),
            DEC_PD_NUM.getType(),
            CHANGE_PD_PRICE.getType(),
            CHANGE_CURRENCY.getType(),
            CHANGE_FEE.getType());

    public static final List<Integer> CHANGE_ENTRY_LIST = List.of(
            ADD_PD.getType(),
            DEL_PD.getType(),
            ADD_PD_NUM.getType(),
            DEC_PD_NUM.getType(),
            ADD_GIVE_PD.getType(),
            DEL_GIVE_PD.getType(),
            CHANGE_PD_PRICE.getType(),
            CHANGE_PD_PACKAGE.getType(),
            CHANGE_CURRENCY.getType());

    public static final List<Integer> CHANGE_PD_NUM = List.of(
            ADD_PD.getType(),
            DEL_PD.getType(),
            ADD_PD_NUM.getType(),
            DEC_PD_NUM.getType(),
            ADD_GIVE_PD.getType(),
            DEL_GIVE_PD.getType());
    /**
     * 变更类型
     */
    private final Integer type;
    /**
     * 描述
     */
    private final String desc;
}
