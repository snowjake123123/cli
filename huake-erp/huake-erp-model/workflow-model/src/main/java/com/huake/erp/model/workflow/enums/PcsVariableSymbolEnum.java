package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 流程变量运算符枚举
 *
 * @author wangkai
 * @since 2023-03-01
 */
@Getter
public enum PcsVariableSymbolEnum {

    GTE(0, ">="),
    GT(1, ">"),
    EQ(2, "="),
    LT(3, "<"),
    LTE(4, "<="),
    CONTAIN(5, "包含"),
    NOT_CONTAIN(6, "不包含"),
    EMPTY(7, "为空"),
    NOT_EMPTY(8, "不为空");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(
                            PcsVariableSymbolEnum.values()).map(PcsVariableSymbolEnum::getCode)
                    .toList();

    /**
     * 代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsVariableSymbolEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsVariableSymbolEnum getByCode(Integer code) {
        return Arrays.stream(PcsVariableSymbolEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
