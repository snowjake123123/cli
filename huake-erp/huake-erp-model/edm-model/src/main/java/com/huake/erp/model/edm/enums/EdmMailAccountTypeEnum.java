package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * EDM营销邮箱账号归属类型
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Getter
@AllArgsConstructor
public enum EdmMailAccountTypeEnum {

    USER(1, "用户"),
    DEPT(2, "部门");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(EdmMailAccountTypeEnum.values()).map(EdmMailAccountTypeEnum::getKey).toList();
    private final Integer key;
    private final String value;


    /**
     * 检查枚举合法性
     *
     * @param value 邮箱类型
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

}
