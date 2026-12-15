package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * @author kimi
 * @since 2023-02-08
 **/
@Getter
@AllArgsConstructor
public enum FieldTypeEnum {
    STRING(0, "字符串"),
    COLL(1, "集合"),
    FILE(2, "文件"),
    BIG_DECIMAL(3, "数值"),
    KEY_VALUE_PAIR(4, "键值对");

    private final Integer type;
    private final String name;


    /**
     * 获取值集合
     */
    private static final List<Integer> TYPE_ENUM_VALUE_LIST =
            Arrays.stream(FieldTypeEnum.values()).map(FieldTypeEnum::getType).toList();

    /**
     * 检查枚举合法性
     *
     * @param type 类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer type) {
        return TYPE_ENUM_VALUE_LIST.contains(type);
    }

}
