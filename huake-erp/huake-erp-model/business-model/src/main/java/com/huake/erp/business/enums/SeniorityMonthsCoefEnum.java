package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public enum SeniorityMonthsCoefEnum {

    ONE_THREE_MONTHS(1, 1, 3, new BigDecimal("0.3")),
    FOUR_SIX_MONTHS(2, 4, 6, new BigDecimal("0.5")),
    SEVEN_NINE_MONTHS(3, 7, 9, new BigDecimal("0.7")),
    TEN_TWELVE_MONTHS(4, 10, 12, new BigDecimal("0.9"));

    private final Integer value;
    /**
     * 司龄（月）范围-开始
     */
    private final Integer startMonths;
    /**
     * 司龄（月）范围-结束
     */
    private final Integer endMonths;
    /**
     * 司龄系数
     */
    private final BigDecimal coef;

    public static BigDecimal getCoefBySeniorityMonths(Integer seniorityMonths) {
        for (SeniorityMonthsCoefEnum value : SeniorityMonthsCoefEnum.values()) {
            if (value.startMonths <= seniorityMonths && value.endMonths >= seniorityMonths) {
                return value.getCoef();
            } else if (seniorityMonths > 12) {
                return BigDecimal.ONE;
            }
        }
        return null;
    }
}
