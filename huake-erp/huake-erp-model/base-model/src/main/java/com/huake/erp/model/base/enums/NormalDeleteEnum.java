package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 未删除、已删除
 *
 * @author xiaokang
 * @since 2022-11-07
 */
@Getter
@AllArgsConstructor
public enum NormalDeleteEnum {
    /*
     *启用
     */
    NORMAL(0, "未删除"),
    /*
     *禁用
     */
    DELETED(1, "已删除");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(NormalDeleteEnum.values()).map(NormalDeleteEnum::getKey).toList();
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

}
