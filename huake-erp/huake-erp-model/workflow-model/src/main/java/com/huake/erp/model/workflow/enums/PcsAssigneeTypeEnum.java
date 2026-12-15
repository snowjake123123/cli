package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 审核方式枚举
 *
 * @author wangkai
 * @since 2023-03-01
 */
@Getter
public enum PcsAssigneeTypeEnum {

    NORMAL(0, "普通串签"),
    COUNTERSIGN(1, "会签"),
    OR_SIGN(2, "或签"),
    PROPORTION_SIGN(3, "比例签");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsAssigneeTypeEnum.values()).map(PcsAssigneeTypeEnum::getCode).toList();

    /**
     * 代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsAssigneeTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsAssigneeTypeEnum getByCode(Integer code) {
        return Arrays.stream(PcsAssigneeTypeEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
