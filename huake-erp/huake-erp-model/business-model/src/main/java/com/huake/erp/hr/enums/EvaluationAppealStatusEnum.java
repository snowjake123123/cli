package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 绩效申诉状态枚举类
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
public enum EvaluationAppealStatusEnum {

    NOT_APPEALED(0, "未申诉"),
    APPEAL_IN_PROGRESS(1, "申诉中"),
    ALREADY_APPEALED(2, "已评估");

    private final Integer value;

    private final String desc;

    EvaluationAppealStatusEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    private static final Map<Integer, EvaluationAppealStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(EvaluationAppealStatusEnum::getValue, Function.identity()));

    public static EvaluationAppealStatusEnum parseByValue(Integer value) {
        return KEY_MAP.get(value);
    }


}
