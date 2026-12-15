package com.huake.erp.hr.service.attendance.internal.model;

/**
 * 前一业务日晚走换得的次日迟到额度。
 *
 * @param userId 员工关联的用户 ID
 * @param minutes 次日可晚到分钟
 * @author lwk
 * @since 2026-11-11
 */
public record HrAttLateArrivalAllowance(Long userId, Integer minutes) {
}
