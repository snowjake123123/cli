package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 角色等级
 *
 * @author xiaokang
 * @since 2022-11-09
 */

@Getter
@AllArgsConstructor
public enum RoleLevelEnum {

    ONE(1, "一级"),

    TWO(2, "二级"),

    THREE(3, "三级");

    private static final List<Integer> ROLE_LEVEL_ENUM_LIST =
            Arrays.stream(RoleLevelEnum.values()).map(RoleLevelEnum::getValue).toList();
    private final Integer value;
    private final String description;


    /**
     * 检查枚举合法性
     *
     * @return boolean
     */
    public static Boolean checkValue(Integer value) {
        return ROLE_LEVEL_ENUM_LIST.contains(value);
    }

    /**
     * 查询名称
     *
     * @param value value
     * @return name
     */
    public static String getName(Integer value) {
        for (RoleLevelEnum e : RoleLevelEnum.values()) {
            if (Objects.equals(e.getValue(), value)) {
                return e.getDescription();
            }
        }
        return "";
    }
}
