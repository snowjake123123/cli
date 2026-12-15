package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单唛头类型枚举
 *
 * @author jiangzc
 * @since 2023-03-13
 */
@Getter
@AllArgsConstructor
public enum BizOrderShippingMarkTypeEnum {

    FRONT_MARK(0, "正唛"),
    SIDE_MARK(1, "侧唛");

    private Integer type;

    private String desc;


}
