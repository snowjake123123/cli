package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 默认状态枚举类
 *
 * @author yuan-y
 * @since 2022-12-06
 */
@Getter
@AllArgsConstructor
public enum DefaultStatusEnum {

    /**
     * 默认
     */
    THE_DEFAULT(0, "默认"),
    /**
     * 非默认
     */
    NOT_DEFAULT(1, "非默认");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(DefaultStatusEnum.values()).map(DefaultStatusEnum::getKey).toList();
    private final Integer key;
    private final String value;


    /**
     * 校验枚举合法性
     *
     * @param key key
     * @return value 是否存在
     */
    public static Boolean checkValue(Integer key) {
        return STATUS_ENUM_VALUE_LIST.contains(key);
    }


    /**
     * 通过key拿value
     *
     * @param key key
     * @return value
     */
    public static String getValueByKey(Integer key) {
        for (DefaultStatusEnum codes : values()) {
            if (codes.key.equals(key)) {
                return codes.value;
            }
        }
        return null;
    }

    public static Integer getKeyByValue(String value) {
        for (DefaultStatusEnum codes : values()) {
            if (codes.value.equals(value)) {
                return codes.key;
            }
        }
        return null;
    }

}
