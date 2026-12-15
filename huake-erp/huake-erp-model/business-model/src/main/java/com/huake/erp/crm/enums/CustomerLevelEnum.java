package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 客户、业务伙伴等级枚举
 *
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
@AllArgsConstructor
public enum CustomerLevelEnum {
    ONE(1, "一星", "★", "一星客户"),
    TWO(2, "二星", "★★", "二星客户"),
    THREE(3, "三星", "★★★", "三星客户"),
    FOUR(4, "四星", "★★★★", "四星客户"),
    FIVE(5, "五星", "★★★★★", "五星客户");
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(CustomerLevelEnum.values()).map(CustomerLevelEnum::getValue).toList();
    private final Integer value;
    private final String level;
    private final String show;
    private final String reportName;


    /**
     * 检查枚举合法性
     *
     * @param value 枚举值
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PD_PLATE_NAMEENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 等级
     */
    public static String getLevelByValue(Integer value) {
        for (CustomerLevelEnum codes : values()) {
            if (codes.getValue().equals(value)) {
                return codes.getLevel();
            }
        }
        return "";
    }

    /**
     * @param show 显示
     * @return 等级
     */
    public static Integer getLevelByShow(String show) {
        for (CustomerLevelEnum codes : values()) {
            if (codes.getShow().equals(show)) {
                return codes.getValue();
            }
        }
        return null;
    }

    /** 通过等级获取值
     * @param level 等级
     * @return {@link Integer }
     */
    public static Integer getValueByLevel(String level) {
        for (CustomerLevelEnum codes : values()) {
            if (codes.getLevel().equals(level)) {
                return codes.getValue();
            }
        }
        return null;
    }

    /**
     *
     * 根据value值获取等级
     *
     * @param value z值
     * @return 等级
     */
    public static String getReportNameByValue(Integer value) {
        for (CustomerLevelEnum codes : values()) {
            if (codes.getValue().equals(value)) {
                return codes.getReportName();
            }
        }
        return null;
    }

}
