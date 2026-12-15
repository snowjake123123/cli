package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈关联对象类型（单向关联，对方详情不反向展示）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkRelationTypeEnum {

    /**
     * 工作任务（co_task_manage）
     */
    TASK(1, "工作任务"),

    /**
     * 工作计划（co_plan_manage）
     */
    PLAN(2, "工作计划"),

    /**
     * 会议记录（co_conference_base_info）
     */
    CONFERENCE(3, "会议记录");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkRelationTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 关联类型值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkRelationTypeEnum getByVal(Integer val) {
        for (HrTalkRelationTypeEnum type : values()) {
            if (Objects.equals(type.getVal(), val)) {
                return type;
            }
        }
        return null;
    }
}
