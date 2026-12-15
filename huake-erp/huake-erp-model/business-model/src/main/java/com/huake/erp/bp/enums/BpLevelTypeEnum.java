package com.huake.erp.bp.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 档案等级枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-13
 */
@Getter
@AllArgsConstructor
public enum BpLevelTypeEnum {

    /**
     * 客户等级
     */
    ONE_STAR(1, "一星客户"),
    TWO_STAR(2, "二星客户"),
    THREE_STAR(3, "三星客户"),
    FOUR_STAR(4, "四星客户"),
    FIVE_STAR(5, "五星客户");

    /**
     * 声明一个key为desc，value为枚举对象的map集合
     */
    private static final Map<String, BpLevelTypeEnum> DESC_MAP = Arrays.stream(BpLevelTypeEnum.values())
            .collect(Collectors.toMap(BpLevelTypeEnum::getDesc, Function.identity()));

    /**
     * 声明一个key为val，value为枚举对象的map集合
     */
    private static final Map<Integer, BpLevelTypeEnum> VAL_MAP = Arrays.stream(BpLevelTypeEnum.values())
            .collect(Collectors.toMap(BpLevelTypeEnum::getVal, Function.identity()));

    private final Integer val;

    private final String desc;

    /**
     * 根据desc获取枚举对象
     *
     * @param desc 枚举值
     * @return 枚举对象
     */
    public static BpLevelTypeEnum parseDesc(String desc) {
        return DESC_MAP.get(desc);
    }

    /**
     * 根据desc获取枚举对象
     *
     * @param val 枚举值
     * @return 枚举对象
     */
    public static BpLevelTypeEnum parseVal(Integer val) {
        return VAL_MAP.get(val);
    }

}
