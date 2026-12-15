package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 完成标识
 *
 * @author heyangyang
 * @since 2023-03-09
 */
@Getter
@AllArgsConstructor
public enum BizOrderComplateStatusEnum {

    INCOMPLETE(0, "未完成"),
    PARTIALLY_COMPLETED(1, "部分完成"),
    COMPLETED(2, "已完成"),
    NEED_NOT(3, "无需处理");

    /**
     * 完成度
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

}
