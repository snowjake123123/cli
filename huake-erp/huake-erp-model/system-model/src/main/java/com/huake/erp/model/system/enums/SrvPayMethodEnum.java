package com.huake.erp.model.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 服务订单付款方式枚举。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Getter
@AllArgsConstructor
public enum SrvPayMethodEnum {

    /**
     * 无（线下未收款等场景；实付为 0 或本值时，订单提交后付款状态直接为已付款）
     */
    NONE(0, "无"),

    /**
     * 对公转账
     */
    BANK(1, "对公转账"),

    /**
     * 微信支付
     */
    WECHAT(2, "微信支付"),

    /**
     * 支付宝
     */
    ALIPAY(3, "支付宝");

    /**
     * 方式值，对应 sys_service_order.pay_method
     */
    private final int value;

    /**
     * 方式中文名
     */
    private final String desc;

    /**
     * 根据值获取枚举。
     *
     * @param value 方式值
     * @return 枚举，未匹配返回 null
     */
    public static SrvPayMethodEnum fromValue(Integer value) {
        return Arrays.stream(SrvPayMethodEnum.values())
                .filter(e -> e.getValue() == value)
                .findFirst().orElse(null);
    }

    /**
     * 根据值获取中文名。
     *
     * @param value 方式值
     * @return 中文名，未匹配返回空串
     */
    public static String get(Integer value) {
        SrvPayMethodEnum en = fromValue(value);
        return en == null ? CharSequenceUtil.EMPTY : en.getDesc();
    }
}
