package com.huake.erp.follower.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 定向分配规则-被分配对象类型枚举
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@AllArgsConstructor
public enum FollowerDirectRuleTargetTypeEnum {

    /**
     * 人员
     */
    USER(1, "人员"),

    /**
     * 部门
     */
    DEPT(2, "部门");

    private final Integer code;
    private final String desc;

    private static final Map<Integer, FollowerDirectRuleTargetTypeEnum> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(FollowerDirectRuleTargetTypeEnum::getCode, Function.identity()));

    public static FollowerDirectRuleTargetTypeEnum getByCode(Integer code) {
        return CODE_MAP.get(code);
    }
}
