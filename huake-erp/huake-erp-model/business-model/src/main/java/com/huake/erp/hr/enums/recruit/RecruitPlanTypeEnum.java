package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 招聘计划需求类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-30
 */
@Getter
@AllArgsConstructor
public enum RecruitPlanTypeEnum {

    NEW_ESTABLISHMENT(1, "新增编制"),
    LEAVE_AS_SUBSTITUTE(2, "离职替补"),
    STRATEGIC_RESERVE(3, "战略储备");

    /**
     * 单据状态
     */
    private final Integer val;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, RecruitPlanTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(RecruitPlanTypeEnum::getVal, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(RecruitPlanTypeEnum.values()).map(RecruitPlanTypeEnum::getVal).toList();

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
