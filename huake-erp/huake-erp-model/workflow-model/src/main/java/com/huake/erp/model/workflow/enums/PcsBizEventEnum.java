package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 流程业务接口枚举
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Getter
public enum PcsBizEventEnum {
    INTERCEPTOR(0, "拦截器"),
    TRIGGER(1, "触发器");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsBizEventEnum.values()).map(PcsBizEventEnum::getCode).toList();

    /**
     * 代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsBizEventEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }


    /**
     * 获取枚举
     *
     * @param code 类型代码
     * @return 枚举对象
     */
    public static PcsBizEventEnum getByCode(Integer code) {
        return Arrays.stream(PcsBizEventEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
