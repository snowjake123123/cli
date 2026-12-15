package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈签字动作类型
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkSignActionEnum {

    /**
     * 提交签字确认（主谈人操作，进入待确认）
     */
    SUBMIT_CONFIRM(1, "提交签字确认"),

    /**
     * 签字
     */
    SIGN(2, "签字"),

    /**
     * 驳回（被面谈人操作，任务回进行中）
     */
    REJECT(3, "驳回");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkSignActionEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 动作值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkSignActionEnum getByVal(Integer val) {
        for (HrTalkSignActionEnum action : values()) {
            if (Objects.equals(action.getVal(), val)) {
                return action;
            }
        }
        return null;
    }
}
