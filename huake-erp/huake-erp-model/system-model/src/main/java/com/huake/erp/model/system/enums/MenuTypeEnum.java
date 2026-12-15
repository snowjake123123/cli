package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 菜单类型
 *
 * @author xiaokang
 * @since 2022-11-09
 */
@Getter
@AllArgsConstructor
public enum MenuTypeEnum {
    /*
     *目录
     */
    TYPE_DIR(0, "目录"),

    /*
     *菜单
     */
    TYPE_MENU(1, "菜单"),

    /*
     *页签
     */
    TYPE_TAB(3, "页签"),

    /**
     * 按钮
     */
    TYPE_BUTTON(2, "按钮");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MenuTypeEnum.values()).map(MenuTypeEnum::getValue).toList();
    private final int value;
    private final String description;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

}
