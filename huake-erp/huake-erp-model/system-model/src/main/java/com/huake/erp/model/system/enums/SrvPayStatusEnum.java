package com.huake.erp.model.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 服务订单付款状态枚举。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Getter
@AllArgsConstructor
public enum SrvPayStatusEnum {

    /**
     * 未付款（订单已完成且未收款，详情页显示确认收款按钮）
     */
    UN_PAID(0, "未付款"),

    /**
     * 已付款（确认收款后终态，不可逆；实付为 0 或付款方式为无的单提交时直接置为已付款）
     */
    PAID(1, "已付款");

    /**
     * 状态值，对应 sys_service_order.pay_status
     */
    private final int value;

    /**
     * 状态中文名
     */
    private final String desc;

    /**
     * 根据值获取枚举。
     *
     * @param value 状态值
     * @return 枚举，未匹配返回 null
     */
    public static SrvPayStatusEnum fromValue(Integer value) {
        return Arrays.stream(SrvPayStatusEnum.values())
                .filter(e -> e.getValue() == value)
                .findFirst().orElse(null);
    }

    /**
     * 根据值获取中文名。
     *
     * @param value 状态值
     * @return 中文名，未匹配返回空串
     */
    public static String get(Integer value) {
        SrvPayStatusEnum en = fromValue(value);
        return en == null ? CharSequenceUtil.EMPTY : en.getDesc();
    }
}
