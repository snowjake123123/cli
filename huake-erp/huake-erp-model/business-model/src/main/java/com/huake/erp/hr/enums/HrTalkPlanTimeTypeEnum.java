package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈自动规则计划时间类型（不支持"触发前"，GGXM-2771 重构）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
public enum HrTalkPlanTimeTypeEnum {

    /**
     * 触发当天指定时刻
     */
    SAME_DAY(1, "触发当天"),

    /**
     * 触发后第 N 天指定时刻（N=1–999，提交日为第 0 天）
     */
    OFFSET_DAY(2, "触发后第N天");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkPlanTimeTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 计划时间类型值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkPlanTimeTypeEnum getByVal(Integer val) {
        for (HrTalkPlanTimeTypeEnum type : values()) {
            if (Objects.equals(type.getVal(), val)) {
                return type;
            }
        }
        return null;
    }
}
