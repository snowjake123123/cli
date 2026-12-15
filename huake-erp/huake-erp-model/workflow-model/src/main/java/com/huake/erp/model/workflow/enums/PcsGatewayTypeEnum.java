package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 网关类型枚举
 *
 * @author wangkai
 * @since 2023-03-01
 */
@Getter
public enum PcsGatewayTypeEnum {

    NONE(0, "无"),
    EXCLUSIVE(1, "排他网关"),
    PARALLEL(2, "并行网关");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsGatewayTypeEnum.values()).map(PcsGatewayTypeEnum::getCode).toList();

    /**
     * 类型代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsGatewayTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsGatewayTypeEnum getByCode(Integer code) {
        return Arrays.stream(PcsGatewayTypeEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }

}
