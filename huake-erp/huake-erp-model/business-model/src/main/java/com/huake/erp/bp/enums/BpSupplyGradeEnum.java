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
public enum BpSupplyGradeEnum {

    /**
     * 供货等级
     */
    ONE_STAR(1, "A"),
    TWO_STAR(2, "B"),
    THREE_STAR(3, "C"),
    FOUR_STAR(4, "D");

    /**
     * 声明一个key为desc，value为枚举对象的map集合
     */
    private static final Map<String, BpSupplyGradeEnum> DESC_MAP = Arrays.stream(BpSupplyGradeEnum.values())
            .collect(Collectors.toMap(BpSupplyGradeEnum::getDesc, Function.identity()));

    /**
     * 声明一个key为val，value为枚举对象的map集合
     */
    private static final Map<Integer, BpSupplyGradeEnum> VAL_MAP = Arrays.stream(BpSupplyGradeEnum.values())
            .collect(Collectors.toMap(BpSupplyGradeEnum::getVal, Function.identity()));

    private final Integer val;

    private final String desc;

    /**
     * 根据desc获取枚举对象
     *
     * @param desc 枚举值
     * @return 枚举对象
     */
    public static BpSupplyGradeEnum parseDesc(String desc) {
        return DESC_MAP.get(desc);
    }

    /**
     * 根据desc获取枚举对象
     *
     * @param val 枚举值
     * @return 枚举对象
     */
    public static BpSupplyGradeEnum parseVal(Integer val) {
        return VAL_MAP.get(val);
    }

}
