package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 复审周期：12个月、24个月、36个月
 *
 * @author kimi
 * @since 2022-11-16
 */
@Getter
@AllArgsConstructor
public enum ReviewCycleEnum {
    /**
     * 复审周期：12月
     */
    TWELVE_MONTH(1, "12个月"),
    /**
     * 复审周期：24月
     */
    TWENTY_FOUR_MONTH(2, "24个月"),
    /**
     * 复审周期：36月
     */
    THIRTY_SIX_MONTH(3, "36个月");
    private static final List<Integer> REVIEW_CYCLE_ENUM_VALUE_LIST =
            Arrays.stream(ReviewCycleEnum.values()).map(ReviewCycleEnum::getValue).toList();
    private final int value;
    private final String description;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return REVIEW_CYCLE_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * 取值
     *
     * @param reviewCycleValue k
     * @return v
     */
    public static String getByValue(Integer reviewCycleValue) {
        for (ReviewCycleEnum codes : values()) {
            if (codes.getValue() == reviewCycleValue) {
                return codes.description;
            }
        }
        return null;
    }

    /**
     * 取值
     *
     * @param description v
     * @return int
     */
    public static Integer getByDescription(String description) {
        for (ReviewCycleEnum codes : values()) {
            if (codes.getDescription().equals(description)) {
                return codes.value;
            }
        }
        return null;
    }


}
