package com.huake.erp.model.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 服务订单状态枚举。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Getter
@AllArgsConstructor
public enum SrvOrderStatusEnum {

    /**
     * 未完成（草稿，可修改/删除/提交）
     */
    UN_SUBMITTED(0, "未完成"),

    /**
     * 已完成（终态，不可修改删除；业务端对客户可见）
     */
    SUBMITTED(1, "已完成");

    /**
     * 状态值，对应 sys_service_order.order_status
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
    public static SrvOrderStatusEnum fromValue(Integer value) {
        return Arrays.stream(SrvOrderStatusEnum.values())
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
        SrvOrderStatusEnum en = fromValue(value);
        return en == null ? CharSequenceUtil.EMPTY : en.getDesc();
    }
}
