package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假勤业务状态。
 *
 * @author xiaokang
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttBusinessStatusEnum {
    DRAFT(1, "草稿"),
    APPROVING(2, "审批中"),
    APPROVED(3, "已通过"),
    REJECTED(4, "已拒绝"),
    CANCELLED(5, "已取消");

    private final Integer code;
    private final String name;
}
