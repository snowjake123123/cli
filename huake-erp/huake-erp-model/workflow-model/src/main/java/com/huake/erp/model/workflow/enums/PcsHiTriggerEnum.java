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
public enum PcsHiTriggerEnum {
    AGREE(0, "审核通过"),
    REJECT(1, "审核驳回"),
    RETURN(2, "审核拒绝");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsHiTriggerEnum.values()).map(PcsHiTriggerEnum::getCode).toList();

    /**
     * 代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsHiTriggerEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
