package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤调整目标类型。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttAdjustTargetTypeEnum {
    DAY_RESULT(1, "日结果"),
    PUNCH_EVENT(2, "打卡事件"),
    ATTENDANCE_BUSINESS(3, "假勤业务"),
    DAY_NODE(4, "考勤节点");

    /**
     * 调整目标类型编码。
     */
    private final Integer code;

    /**
     * 调整目标类型名称。
     */
    private final String name;
}
