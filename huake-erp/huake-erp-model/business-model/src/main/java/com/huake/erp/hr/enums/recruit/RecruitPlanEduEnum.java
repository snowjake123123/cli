package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 招聘计划学历要求
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-30
 */
@Getter
@AllArgsConstructor
public enum RecruitPlanEduEnum {

    UNLIMITED(1, "不限"),
    DOCTOR(2, "博士及以上"),
    MASTER(3, "硕士及以上"),
    UNDERGRADUATE(4, "本科及以上"),
    JUNIOR_COLLEGE(5, "大专及以上"),
    SENIOR_HIGH(6, "高中及以上"),
    JUNIOR_HIGH(7, "初中及以上"),
    PRIMARY_SCHOOL(8, "小学及以上");

    /**
     * 单据状态
     */
    private final Integer val;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, RecruitPlanEduEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(RecruitPlanEduEnum::getVal, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(RecruitPlanEduEnum.values()).map(RecruitPlanEduEnum::getVal).toList();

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
