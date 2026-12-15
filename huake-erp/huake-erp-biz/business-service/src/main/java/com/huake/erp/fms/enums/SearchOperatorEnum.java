package com.huake.erp.fms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 运算符枚举
 *
 * @author kimi
 * @since 2026-05-06
 **/
@Getter
@AllArgsConstructor
public enum SearchOperatorEnum {
    // 1-等于，2-大于，3-小于，4-大于等于，5-小于等于，6-介于
    EQ(1, "等于", "="),
    GT(2, "大于", ">"),
    LT(3, "小于", "<"),
    GE(4, "大于等于", ">="),
    LE(5, "小于等于", "<="),
    BETWEEN(6, "介于", "BETWEEN");

    private final Integer value;
    private final String name;
    private final String symbol;
}
