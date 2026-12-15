package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 导入人员匹配使用的员工档案快照。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
public class HrAttEmployeeMatchDto {
    private Long employeeId;
    private Long userId;
    private String employeeNo;
    private String employeeName;
    private Long deptId;
    private String deptName;
    private Integer employeeStatus;
}
