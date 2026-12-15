package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 绩效评估状态枚举类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
public enum EvaluationStatusEnum {

    NOT_EVALUATED(0, "未评估"),
    UNDER_EVALUATION(1, "评估中"),
    EVALUATED(2, "已评估"),
    OVERDUE(3, "已逾期"),
    CONFIRMED(4, "已确认"),
    ARCHIVED(5, "已归档"),
    CANCEL(6, "已作废");

    private final Integer value;

    private final String desc;

    EvaluationStatusEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }


    private static final Map<Integer, EvaluationStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(EvaluationStatusEnum::getValue, Function.identity()));

    public static EvaluationStatusEnum parseByValue(Integer value) {
        return KEY_MAP.get(value);
    }


}
