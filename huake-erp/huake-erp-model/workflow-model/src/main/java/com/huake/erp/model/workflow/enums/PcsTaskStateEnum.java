package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 流程节点状态枚举
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Getter
public enum PcsTaskStateEnum {

    NONE(0, "未完成"),
    DONE(1, "已完成");

    private final Integer code;
    private final String desc;

    PcsTaskStateEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsTaskStateEnum getByCode(Integer code) {
        return Arrays.stream(PcsTaskStateEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
