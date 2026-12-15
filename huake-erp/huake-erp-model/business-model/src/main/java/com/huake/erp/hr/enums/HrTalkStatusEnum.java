package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈任务状态（值序即列表默认排序序）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkStatusEnum {

    /**
     * 待面谈：人工新增默认态；自动生成任务初始态
     */
    WAIT_TALK(1, "待面谈"),

    /**
     * 进行中：已开始面谈
     */
    TALKING(2, "进行中"),

    /**
     * 待确认：已提交签字确认，等待双方签字
     */
    WAIT_CONFIRM(3, "待确认"),

    /**
     * 已完成：终态
     */
    FINISHED(4, "已完成"),

    /**
     * 已取消：终态
     */
    CANCELED(5, "已取消");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 状态值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkStatusEnum getByVal(Integer val) {
        for (HrTalkStatusEnum status : values()) {
            if (Objects.equals(status.getVal(), val)) {
                return status;
            }
        }
        return null;
    }
}
