package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 组织员工及其主部门（考勤组范围选择的数据源行投影）。
 *
 * <p>以员工档案为主体：排除离职档案，未关联账号的员工照常返回；账号仅作补充信息，
 * 关联账号须未删除且非禁用；主部门取 `hr_employee_file_dept_post.is_main = 1`，
 * 无主部门时部门相关字段为空。</p>
 *
 * @author lwk
 * @since 2026-09-17
 */
@Getter
@Setter
@ApiModel("组织员工及主部门")
public class HrAttEmployeeMainDeptVo {

    @ApiModelProperty("账号ID，未关联账号时为空")
    private Long userId;

    @ApiModelProperty("姓名（档案姓名优先）")
    private String realName;

    @ApiModelProperty("账号状态 0正常 1禁用，未关联账号时为空")
    private String userStatus;

    @ApiModelProperty("主部门ID，无主部门时为空")
    private Long deptId;

    @ApiModelProperty("主部门状态 0启用 1停用，无主部门时为空")
    private String deptStatus;
}