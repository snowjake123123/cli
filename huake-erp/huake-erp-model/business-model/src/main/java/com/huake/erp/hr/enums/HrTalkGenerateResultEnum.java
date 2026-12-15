package com.huake.erp.hr.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 面谈自动生成判定结果
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
public enum HrTalkGenerateResultEnum {

    /**
     * 已生成新任务
     */
    GENERATED(1, "已生成"),

    /**
     * 已有同员工同场景未完成自动任务；首次拦截后不再生成
     */
    AUTO_TASK_EXISTS(2, "已有同场景未完成自动任务"),

    /**
     * 该员工该场景已存在人工任务
     */
    MANUAL_TASK_EXISTS(3, "已有同场景未完成手动任务"),

    /**
     * 主管无主岗/无账号且无备选主谈人，跳过生成
     */
    NO_INTERVIEWER(4, "主谈人及备选均无法匹配"),

    /**
     * 员工档案不存在或入职申请未匹配到档案
     */
    EMPLOYEE_NOT_FOUND(5, "员工档案不存在"),

    /**
     * 员工档案没有有效部门
     */
    NO_VALID_DEPARTMENT(6, "员工档案没有有效部门"),

    /**
     * 员工不符合规则适用范围
     */
    SCOPE_NOT_MATCHED(7, "员工不符合规则适用范围"),

    /**
     * 被面谈人与最终匹配的主谈人为同一账号
     */
    SAME_INTERVIEWER(8, "被面谈人与主谈人为同一人"),

    /**
     * 独立提交的永久尝试标记；后续异常或任务回滚均不恢复生成机会。
     */
    ATTEMPT_CONSUMED(9, "已消耗生成机会");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrTalkGenerateResultEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    /**
     * 按值查枚举
     *
     * @param val 结果值
     * @return 对应枚举，未匹配返回 null
     */
    public static HrTalkGenerateResultEnum getByVal(Integer val) {
        for (HrTalkGenerateResultEnum result : values()) {
            if (Objects.equals(result.getVal(), val)) {
                return result;
            }
        }
        return null;
    }
}
