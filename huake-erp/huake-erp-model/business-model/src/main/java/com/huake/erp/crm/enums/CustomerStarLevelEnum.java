package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 客户星级标签枚举
 *
 * @author lw
 * @since 2024-12-18
 **/
@Getter
@AllArgsConstructor
public enum CustomerStarLevelEnum {

    ZERO(0, "L0"),
    ONE(1, "L1"),
    TWO(2, "L2"),
    THREE(3, "L3"),
    FOUR(4, "L4"),
    FIVE(5, "L5");
    /**
     * 获取值集合
     */
    private static final List<Integer> STAR_LEVEL_VALUE_LIST =
            Arrays.stream(CustomerStarLevelEnum.values()).map(CustomerStarLevelEnum::getValue).toList();
    private final Integer value;
    private final String level;


    /**
     * 检查枚举合法性
     *
     * @param value 枚举值
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return STAR_LEVEL_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 等级
     */
    public static String getLevelByValue(Integer value) {
        for (CustomerStarLevelEnum codes : values()) {
            if (codes.getValue().equals(value)) {
                return codes.getLevel();
            }
        }
        return "";
    }

    /**
     * 通过等级获取值
     *
     * @param level 等级
     * @return {@link Integer }
     */
    public static Integer getValueByLevel(String level) {
        for (CustomerStarLevelEnum codes : values()) {
            if (codes.getLevel().equals(level)) {
                return codes.getValue();
            }
        }
        return null;
    }

}
