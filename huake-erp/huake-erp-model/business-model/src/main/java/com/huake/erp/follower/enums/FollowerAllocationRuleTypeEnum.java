package com.huake.erp.follower.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 跟单分配规则类型枚举
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@AllArgsConstructor
public enum FollowerAllocationRuleTypeEnum {

    /**
     * 轮流分配
     */
    ROTATION(1, "轮流分配"),

    /**
     * 空闲分配
     */
    IDLE(2, "空闲分配"),

    /**
     * 定向分配
     */
    DIRECT(3, "定向分配");

    private final Integer code;
    private final String desc;

    private static final Map<Integer, FollowerAllocationRuleTypeEnum> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(FollowerAllocationRuleTypeEnum::getCode, Function.identity()));

    public static FollowerAllocationRuleTypeEnum getByCode(Integer code) {
        return CODE_MAP.get(code);
    }

    public static boolean isValid(Integer code) {
        return CODE_MAP.containsKey(code);
    }
}
