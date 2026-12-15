package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 流程节点类型枚举
 *
 * @author wangkai
 * @since 2023-03-01
 */
@Getter
public enum PcsTaskEventEnum {

    USER(0, "用户节点"),
    START(1, "开始节点"),
    END(2, "结束节点"),
    GATEWAY(3, "网关节点");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsTaskEventEnum.values()).map(PcsTaskEventEnum::getCode).toList();

    /**
     * 类型代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsTaskEventEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsTaskEventEnum getByCode(Integer code) {
        return Arrays.stream(PcsTaskEventEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
