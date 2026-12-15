package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤导入手动匹配员工候选响应。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel("考勤导入手动匹配员工候选响应")
public class HrAttImportEmployeePageRespVo {

    /**
     * 当前组织员工档案ID，手动匹配时回传此值。
     */
    @ApiModelProperty(value = "当前组织员工档案ID，手动匹配时回传此值")
    private Long employeeId;

    /**
     * 员工系统工号，不作为钉钉自动匹配依据。
     */
    @ApiModelProperty(value = "员工系统工号，不作为钉钉自动匹配依据")
    private String employeeNo;

    /**
     * 员工姓名。
     */
    @ApiModelProperty(value = "员工姓名")
    private String employeeName;

    /**
     * 员工主部门ID。
     */
    @ApiModelProperty(value = "员工主部门ID")
    private Long deptId;

    /**
     * 员工主部门名称。
     */
    @ApiModelProperty(value = "员工主部门名称")
    private String deptName;

    /**
     * 员工任职状态，3表示已离职；保留历史账号的离职员工允许导入。
     */
    @ApiModelProperty(value = "员工任职状态，3表示已离职；保留历史账号的离职员工允许导入")
    private Integer employeeStatus;

    /**
     * 是否已离职，由employeeStatus=3派生。
     */
    @ApiModelProperty(value = "是否已离职，由employeeStatus=3派生")
    private Boolean resigned;
}
