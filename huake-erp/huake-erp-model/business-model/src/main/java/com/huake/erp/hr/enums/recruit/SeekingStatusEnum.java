package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 求职状态枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-08
 */
@Getter
@AllArgsConstructor
public enum SeekingStatusEnum {

    DIMISSION_ANY_TIME(1, "离职-随时到岗"),
    JOB_WITHIN_MONTH(2, "在职-月内到岗"),
    JOB_CONSIDER(3, "在职-考虑机会"),
    JOB_WITHOUT_REGARD(4, "在职-暂不考虑");

    /**
     * 单据状态
     */
    private final Integer val;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, SeekingStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(SeekingStatusEnum::getVal, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(SeekingStatusEnum.values()).map(SeekingStatusEnum::getVal).toList();

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        if (!checkValue(value)) {
            return null;
        }
        return KEY_MAP.get(value).getDesc();
    }

}
