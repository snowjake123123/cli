package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 补卡节点占位状态。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@AllArgsConstructor
public enum HrAttPatchReservationStatusEnum {
    APPROVING(1, "审批中"),
    EFFECTIVE(2, "已生效"),
    RELEASED(3, "已释放");

    private final Integer code;
    private final String name;
}
