package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单追溯方向
 *
 * @author wangkai
 * @since 2023-05-05
 */
@Getter
@AllArgsConstructor
public enum WmsOrderTraceDirectionEnum {

    ALL(0, "全部"),
    FORWARD(1, "向前追溯"),
    BACKWARD(2, "向后追溯");

    private final Integer value;

    private final String desc;

}
