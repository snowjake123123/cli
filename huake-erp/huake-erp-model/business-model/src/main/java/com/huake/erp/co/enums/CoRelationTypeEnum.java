package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 协同办公关联表被关联id类型
 *
 * @author lw
 * @version 1.0
 * @since 2025-02-16
 */
@Getter
@AllArgsConstructor
public enum CoRelationTypeEnum {

    /**
     * 协同办公关联表被关联id类型
     */
    MEETING(1, "会议", "CoRelationTypeEnum.MEETING"),
    PLAN(2, "计划", "CoRelationTypeEnum.PLAN"),
    TASK(3, "任务", "CoRelationTypeEnum.TASK");


    private final Integer val;

    private final String desc;

    /**
     * 国际化 key
     */
    private final String i18nKey;


    public static Integer getValByDesc(String desc) {
        for (CoRelationTypeEnum e : values()) {
            if (e.desc.equals(desc)) {
                return e.val;
            }
        }
        return null;
    }

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoRelationTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }
}
