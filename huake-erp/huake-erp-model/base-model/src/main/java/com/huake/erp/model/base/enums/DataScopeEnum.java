package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 字段权限枚举
 *
 * @author xiaokang
 * @since 2023-07-01
 */
@Getter
@AllArgsConstructor
public enum DataScopeEnum {


    ALL(0, "全部"),

    SELF(1, "仅自己"),

    CHARGE_LEADER_WITH_UNDERLING(2, "分管员工及下属"),

    DIRECTION_LEADER_WITH_UNDERLING(3, "直属员工及下属"),

    DEPT(4, "所在部门"),

    DEPT_WITH_SUB(5, "所在部门以及下属部门员工"),

    DIRECTION_LEADER_DEPT(6, "主管部门员工"),

    DIRECTION_LEADER_DEPT_WITH_SUB(7, "主管部门及子部门员工"),

    LEADER_WITH_UNDERLING(8, "直属下属及分管下属"),

    ALL_WITH_UNDERLING(9, "全部下属员工"),

    CUSTOM(99, "自定义");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(DataScopeEnum.values()).map(DataScopeEnum::getKey).toList();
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
     * 通过key拿DataScopeEnum
     *
     * @param key key
     * @return #{@link DataScopeEnum}
     */
    public static DataScopeEnum getEnumByKey(Integer key) {
        for (DataScopeEnum codes : values()) {
            if (codes.key.equals(key)) {
                return codes;
            }
        }
        return null;
    }

}
