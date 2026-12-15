package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 流程状态枚举
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Getter
public enum PcsMyFlowStateEnum {

    AGREED(1, "通过", "PcsMyFlowStateEnum.AGREED"),
    REJECTED(2, "拒绝", "PcsMyFlowStateEnum.REJECTED");

    private final Integer code;
    private final String desc;
    private final String i18nKey;


    PcsMyFlowStateEnum(Integer code, String desc, String i18nKey) {
        this.code = code;
        this.desc = desc;
        this.i18nKey = i18nKey;
    }

    /**
     * 获取枚举
     *
     * @param code 类型代码
     * @return 枚举对象
     */
    public static PcsMyFlowStateEnum getByCode(Integer code) {
        return Arrays.stream(PcsMyFlowStateEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断是否存在该流程状态
     *
     * @param code 流程状态代码
     * @return true/false
     */
    public static Boolean isFlowState(Integer code) {
        return Arrays.stream(PcsMyFlowStateEnum.values()).anyMatch(te -> te.getCode().equals(code));
    }
}
