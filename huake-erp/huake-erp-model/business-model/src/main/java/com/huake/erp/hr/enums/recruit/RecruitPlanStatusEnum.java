package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-27
 */
@Getter
@AllArgsConstructor
public enum RecruitPlanStatusEnum {

    NOT_YET_STARTED(1, "未开始"),
    UNDER_WAY(2, "进行中"),
    PAUSED(3, "已暂停"),
    COMPLETED(4, "已完成");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, RecruitPlanStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(RecruitPlanStatusEnum::getValue, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(RecruitPlanStatusEnum.values()).map(RecruitPlanStatusEnum::getValue).toList();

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
