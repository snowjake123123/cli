package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

/**
 * 按钮类型
 *
 * @author wangkai
 * @since 2023-10-09
 */

@Getter
@AllArgsConstructor
public enum MenuBtnTypeEnum {

    ONE(1, "基础功能", "group_basic"),

    TWO(2, "高级功能", "group_advanced"),

    THREE(3, "限制功能", "group_limitation");

    private final Integer value;
    private final String description;
    private final String permission;


    /**
     * 检查枚举合法性
     *
     * @return boolean
     */
    public static Boolean checkValue(Integer value) {
        return Arrays.stream(MenuBtnTypeEnum.values()).map(MenuBtnTypeEnum::getValue).toList().contains(value);
    }

    /**
     * 查询名称
     *
     * @param value value
     * @return name
     */
    public static String getName(Integer value) {
        for (MenuBtnTypeEnum e : MenuBtnTypeEnum.values()) {
            if (Objects.equals(e.getValue(), value)) {
                return e.getDescription();
            }
        }
        return "";
    }

    /**
     * 查询权限标识
     *
     * @param value value
     * @return permission
     */
    public static String getPermission(Integer value) {
        for (MenuBtnTypeEnum e : MenuBtnTypeEnum.values()) {
            if (Objects.equals(e.getValue(), value)) {
                return e.getPermission();
            }
        }
        return "";
    }
}
