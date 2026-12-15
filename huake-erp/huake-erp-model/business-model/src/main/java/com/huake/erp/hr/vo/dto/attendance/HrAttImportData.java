package com.huake.erp.hr.vo.dto.attendance;

/**
 * 考勤导入标准化数据，仅允许五种已声明的业务类型。
 *
 * @author lwk
 * @since 2026-08-12
 */
public sealed interface HrAttImportData permits HrAttDailyImportDataDto, HrAttLeaveImportDataDto,
        HrAttOvertimeImportDataDto, HrAttTravelImportDataDto, HrAttOutImportDataDto {
}
