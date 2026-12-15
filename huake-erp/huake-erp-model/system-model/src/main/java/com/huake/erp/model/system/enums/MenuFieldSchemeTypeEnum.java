package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 字段方案类型
 *
 * @author wangkai
 * @since 2023-06-28
 */

@Getter
@AllArgsConstructor
public enum MenuFieldSchemeTypeEnum {

    LIST(1, "列表"),

    DETAIL(2, "详情"),

    CHILD(3, "其他");

    private final Integer type;
    private final String name;


    /**
     * 检查枚举合法性
     *
     * @param type value
     * @return boolean
     */
    public static boolean checkValue(Integer type) {
        return Arrays.stream(MenuFieldSchemeTypeEnum.values())
                .anyMatch(e -> Objects.equals(e.getType(), type));
    }
}
