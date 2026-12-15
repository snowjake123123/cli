package com.huake.erp.model.system.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 服务订单类型枚举（增减方向）。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Getter
@AllArgsConstructor
public enum SrvOrderTypeEnum {

    /**
     * 增加（全部服务类型可用）
     */
    INCREASE(1, "增加"),

    /**
     * 减少（三类服务类型行均可选，2026-09-07 裁定放开类型限制：
     * 资源增购减少=逆向纠错、功能模块减少=关闭模块、版本套餐减少=仅记录单据）
     */
    DECREASE(2, "减少");

    /**
     * 类型值，对应 sys_service_order.order_type
     */
    private final int value;

    /**
     * 类型中文名
     */
    private final String desc;

    /**
     * 根据值获取枚举。
     *
     * @param value 类型值
     * @return 枚举，未匹配返回 null
     */
    public static SrvOrderTypeEnum fromValue(Integer value) {
        return Arrays.stream(SrvOrderTypeEnum.values())
                .filter(e -> e.getValue() == value)
                .findFirst().orElse(null);
    }

    /**
     * 根据值获取中文名。
     *
     * @param value 类型值
     * @return 中文名，未匹配返回空串
     */
    public static String get(Integer value) {
        SrvOrderTypeEnum en = fromValue(value);
        return en == null ? CharSequenceUtil.EMPTY : en.getDesc();
    }
}
