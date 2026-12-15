package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈自动生成触发申请（5 值，GGXM-2771 重构 B1①；替代旧 HrTalkTriggerBaseEnum）
 *
 * <p>数据源：1 入职申请 hr_employee_onboard_base、2 转正申请 hr_employee_regular_apply_base、
 * 3 调动申请 hr_employee_transfer_apply（调岗/晋升/降级全部触发，B1②）、
 * 4 离职申请 hr_employee_leave_apply、5 绩改申请（单据本期不存在，选项预留不命中，B1 备注）。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
public enum HrTalkTriggerApplyEnum {

    /**
     * 入职申请
     */
    ONBOARD_APPLY(1, "入职申请"),

    /**
     * 转正申请
     */
    REGULAR_APPLY(2, "转正申请"),

    /**
     * 调动申请（调岗、晋升、降级）
     */
    TRANSFER_APPLY(3, "调动申请"),

    /**
     * 离职申请
     */
    LEAVE_APPLY(4, "离职申请"),

    /**
     * 绩改申请（本期无数据源，预留）
     */
    PERFORMANCE_IMPROVE_APPLY(5, "绩改申请");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkTriggerApplyEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 触发申请值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkTriggerApplyEnum getByVal(Integer val) {
        for (HrTalkTriggerApplyEnum apply : values()) {
            if (Objects.equals(apply.getVal(), val)) {
                return apply;
            }
        }
        return null;
    }
}
