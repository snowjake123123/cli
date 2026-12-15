package com.huake.erp.fms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 借款单扣除类型枚举
 *
 * @author lwk
 * @date 2025/12/15
 */
@Getter
@AllArgsConstructor
public enum FmsBorrowDeductionTypeEnum {

    /**
     * 扣除
     */
    DEDUCTION(1, "扣除"),
    /**
     * 冲回
     */
    REVERSAL(2, "冲回");

    private final Integer code;

    private final String desc;
}
