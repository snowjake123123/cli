package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 假期发放圈定员工行（组织在职员工 + 角色集合，发放引擎圈人与手动发放校验用）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
public final class HrAttGrantEmployeeDto {

    /**
     * 组织用户ID
     */
    private Long userId;

    /**
     * 员工档案ID
     */
    private Long employeeId;

    /**
     * 入职日期
     */
    private Date entryDate;

    /**
     * 转正日期
     */
    private Date regularDate;

    /**
     * 员工状态：1试用期 2已转正 3已离职 4退休 5待岗/停工
     */
    private Integer employeeStatus;

    /**
     * 首次参加工作日期
     */
    private Date firstWorkDate;

    /**
     * 性别（hr_employee_file_base.gender 原值）
     */
    private String gender;

    /**
     * 主部门ID
     */
    private Long mainDeptId;

    /**
     * 角色ID聚合文本（GROUP_CONCAT 逗号分隔，SQL 查询直出）
     */
    private String roleIdsText;

    /**
     * 角色ID集合（由 roleIdsText 解析）
     */
    private List<Long> roleIds;
}
