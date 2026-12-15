package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 字段权限 自定义数据类型枚举
 *
 * @author xiaokang
 * @since 2023-07-01
 */
@Getter
@AllArgsConstructor
public enum DataScopeCustomTypeEnum {

    DEPT(0, "部门"),

    PERSON(1, "个人");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(DataScopeCustomTypeEnum.values()).map(DataScopeCustomTypeEnum::getKey).toList();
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
