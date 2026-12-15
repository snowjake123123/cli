package com.huake.erp.follower.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 跟单/制单配置类型枚举
 *
 * @author system
 * @since 2026-04-10
 */
@Getter
@AllArgsConstructor
public enum FollowerOrderTypeEnum {
    DOMESTIC_FOLLOWER(1, "内销跟单"),
    EXPORT_FOLLOWER(2, "出口跟单"),
    SUPPLY_PREPARED(3, "供货制单"),
    PURCHASE_PREPARED(4, "采购制单"),
    LOGISTICS_PREPARED(5, "物流制单");

    private static final Map<Integer, FollowerOrderTypeEnum> CODE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(FollowerOrderTypeEnum::getCode, Function.identity()));
    private final Integer code;
    private final String desc;

    public static FollowerOrderTypeEnum getByCode(Integer code) {
        return CODE_MAP.get(code);
    }
}
