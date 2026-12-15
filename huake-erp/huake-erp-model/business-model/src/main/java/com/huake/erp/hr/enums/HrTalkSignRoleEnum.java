package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈签字角色
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkSignRoleEnum {

    /**
     * 被面谈人
     */
    INTERVIEWEE(1, "被面谈人"),

    /**
     * 主谈人
     */
    INTERVIEWER(2, "主谈人");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkSignRoleEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 角色值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkSignRoleEnum getByVal(Integer val) {
        for (HrTalkSignRoleEnum role : values()) {
            if (Objects.equals(role.getVal(), val)) {
                return role;
            }
        }
        return null;
    }
}
