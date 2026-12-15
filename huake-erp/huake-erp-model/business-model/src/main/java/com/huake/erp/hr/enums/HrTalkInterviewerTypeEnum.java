package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈自动规则主谈人类型（三选，GGXM-2771 重构 B12）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
public enum HrTalkInterviewerTypeEnum {

    /**
     * 直属主管（员工绑定用户的 sys_user.immediate_leader 账号id）
     */
    DIRECT_MANAGER(1, "直属主管"),

    /**
     * 部门负责人（配置部门 interviewer_dept_id 的 sys_dept.dept_leader）
     */
    DEPT_LEADER(2, "部门负责人"),

    /**
     * 指定人员（规则 interviewer_user_id）
     */
    SPECIFIED_USER(3, "指定人员");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkInterviewerTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 主谈人类型值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkInterviewerTypeEnum getByVal(Integer val) {
        for (HrTalkInterviewerTypeEnum type : values()) {
            if (Objects.equals(type.getVal(), val)) {
                return type;
            }
        }
        return null;
    }
}
