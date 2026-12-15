package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期类型适用人员范围（PRD 3.4.4：全部、自定义，默认全部）。
 *
 * <p>自定义范围时条件组明细见 hr_att_leave_scope_group / hr_att_leave_scope_cond；
 * 全部人员时不落条件组记录。</p>
 *
 * @author lwk
 * @since 2026-09-11
 */
@Getter
@AllArgsConstructor
public enum HrAttLeaveScopeTypeEnum {
    ALL(1, "全部人员"),
    CUSTOM(2, "自定义范围");

    private final Integer code;
    private final String name;
}
