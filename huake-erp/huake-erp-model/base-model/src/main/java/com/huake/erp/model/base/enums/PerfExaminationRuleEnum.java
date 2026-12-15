package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考核规则类型评审
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@AllArgsConstructor
public enum PerfExaminationRuleEnum {

    WEIGHT(0, "权重"),

    SCORE(1, "分数");

    private final int value;

    private final String desc;

}
