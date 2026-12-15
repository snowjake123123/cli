package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 账号来源枚举
 *
 * @author lwk
 * @date 2025/08/25
 */
@Getter
@AllArgsConstructor
public enum AccountSourceEnum {

    /**
     * 注册
     */
    REGISTER(0, "注册"),

    /**
     * 试用
     */
    TRIAL(1, "试用");

    private static final List<Integer> ALL_VALUE_LIST =
            Arrays.stream(AccountSourceEnum.values()).map(AccountSourceEnum::getValue).toList();

    private final Integer value;
    private final String description;

    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return ALL_VALUE_LIST.contains(value);
    }
}
