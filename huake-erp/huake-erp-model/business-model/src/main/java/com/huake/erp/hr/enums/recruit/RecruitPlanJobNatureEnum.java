package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 招聘计划职位性质
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-30
 */
@Getter
@AllArgsConstructor
public enum RecruitPlanJobNatureEnum {

    FULL_TIME(1, "全职"),
    INTERNSHIP(2, "实习"),
    OUTSOURCING(3, "外包"),
    LABOUR(4, "劳务"),
    PART_TIME(5, "兼职"),
    COUNSELOR(6, "顾问");

    /**
     * 单据状态
     */
    private final Integer val;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, RecruitPlanJobNatureEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(RecruitPlanJobNatureEnum::getVal, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(RecruitPlanJobNatureEnum.values()).map(RecruitPlanJobNatureEnum::getVal).toList();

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
        if (Boolean.FALSE.equals(checkValue(value))) {
            return null;
        }
        return KEY_MAP.get(value).getDesc();
    }

}
