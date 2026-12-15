package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
@AllArgsConstructor
public enum CrmOperateEsTypeEnum {

    EDIT(0, "修改"),
    ADD(1, "增加"),
    DEL(2, "删除"),
    MERGE(3, "合并");
    private final Integer value;
    private final String type;


    /**
     * 获取值集合
     */
    private static final List<Integer> OPERATE_TYPE_ENUM_VALUE_LIST =
            Arrays.stream(OperateTypeEnum.values()).map(OperateTypeEnum::getValue).toList();

    /**
     * 检查枚举合法性
     *
     * @param value 操作类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return OPERATE_TYPE_ENUM_VALUE_LIST.contains(value);
    }
}
