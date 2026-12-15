package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 产假及产检假额度归属计算使用的申请事实。
 *
 * @author xiaokang
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public class HrAttMaternityLeaveFact {
    private final HrAttApply apply;
    private final HrAttLeave leave;
    private final HrAttLeaveType type;
}
