package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目方案审批状态枚举（co_wr_project.approval_status）
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Getter
@AllArgsConstructor
public enum ProjectApprovalStatusEnum {

    /**
     * 草稿
     */
    DRAFT(1, "草稿"),

    /**
     * 审批中
     */
    PENDING(2, "审批中"),

    /**
     * 审批通过
     */
    APPROVED(3, "审批通过"),

    /**
     * 审批驳回
     */
    REJECTED(4, "审批驳回");

    /**
     * 状态编码
     */
    private final Integer code;

    /**
     * 状态名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 状态编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static ProjectApprovalStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectApprovalStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
