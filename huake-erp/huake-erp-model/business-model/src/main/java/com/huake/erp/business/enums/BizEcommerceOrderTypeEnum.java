package com.huake.erp.business.enums;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 电商订单类型枚举
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@AllArgsConstructor
public enum BizEcommerceOrderTypeEnum {

    ONLINE_ORDER(BizSourceBillTypeEnum.ONLINE_ORDER.getValue(), "在线订单",
            BizSourceBillTypeEnum.ONLINE_ORDER, SysRuleBillCodeEnum.ONLINE_ORDER),
    CROSS_BORDER_ORDER(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue(), "跨境订单",
            BizSourceBillTypeEnum.CROSS_BORDER_ORDER, SysRuleBillCodeEnum.CROSS_BORDER_ORDER);

    /**
     * 订单类型值
     */
    private final Integer value;

    /**
     * 类型描述
     */
    private final String desc;

    /**
     * 对应源单类型
     */
    private final BizSourceBillTypeEnum billTypeEnum;

    /**
     * 对应单据编号规则
     */
    private final SysRuleBillCodeEnum codeRuleEnum;

    private static final Map<Integer, BizEcommerceOrderTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BizEcommerceOrderTypeEnum::getValue, Function.identity()));

    /**
     * 按值获取枚举
     *
     * @param value 类型值
     * @return 电商订单类型枚举
     */
    public static BizEcommerceOrderTypeEnum getByValue(Integer value) {
        return KEY_MAP.get(value);
    }
}
