package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤申请可靠事件类型。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@AllArgsConstructor
public enum HrAttApplyEventTypeEnum {
    APPLY_EFFECT(1, "申请审批通过后生效"),
    APPLY_REJECT_RELEASE(2, "申请审批拒绝释放资源"),
    CANCEL_EFFECT(3, "取消审批通过后逆向处理"),
    CANCEL_REJECT_RELEASE(4, "取消审批拒绝释放预占"),
    PATCH_POST(5, "补卡落账与重算"),
    PATCH_REVOKE(6, "补卡撤销与重算"),
    TRAVEL_EXPENSE_UNBIND(7, "出差报销解绑"),
    MATERNITY_EDIT_EFFECT(8, "产假修改审批通过后重算");

    private final Integer code;
    private final String name;
}
