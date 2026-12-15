package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 默认状态枚举类
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Getter
@AllArgsConstructor
public enum SubmitEnum {

    /**
     * 未提交
     */
    UN_SUBMIT(0, "未提交"),
    /**
     * 已提交
     */
    SUBMIT(1, "已提交");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(SubmitEnum.values()).map(SubmitEnum::getKey).toList();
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
        for (SubmitEnum codes : values()) {
            if (codes.key.equals(key)) {
                return codes.value;
            }
        }
        return null;
    }

    public static Integer getKeyByValue(String value) {
        for (SubmitEnum codes : values()) {
            if (codes.value.equals(value)) {
                return codes.key;
            }
        }
        return null;
    }

}
