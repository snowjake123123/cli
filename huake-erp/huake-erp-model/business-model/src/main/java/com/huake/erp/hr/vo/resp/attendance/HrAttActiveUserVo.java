package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 组织在职员工及其主部门（归属计算的输入投影）。
 *
 * <p>人员口径为「组织内启用账号 ∪ 关联了账号的员工档案」，排除禁用账号与离职档案；
 * 部门一律取员工档案主部门（`hr_employee_file_dept_post.is_main = 1`），
 * 未关联员工档案的用户部门为空，只能靠「全部」或「直接人员」命中。</p>
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("组织在职员工及主部门")
public class HrAttActiveUserVo {

    @ApiModelProperty("组织用户ID（业务主体锚点）")
    private Long userId;

    @ApiModelProperty("员工姓名（取员工档案 employee_name）")
    private String employeeName;

    @ApiModelProperty("员工工号")
    private String employeeNo;

    @ApiModelProperty("员工档案ID，未关联档案时为空")
    private Long employeeId;

    @ApiModelProperty("主部门ID，未关联档案或无主部门时为空")
    private Long deptId;

    @ApiModelProperty("主部门名称")
    private String deptName;

    @ApiModelProperty("账号状态 0正常 1禁用（前端选人时用于灰显）")
    private String userStatus;

    @ApiModelProperty("主部门状态 0启用 1停用（前端选人时用于灰显）")
    private String deptStatus;
}
