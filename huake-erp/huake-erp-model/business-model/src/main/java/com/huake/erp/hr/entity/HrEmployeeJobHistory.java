package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;


/**
 * @author jiangzc
 * @since 2026-04-03
 */
@Data
@TableName("hr_employee_job_history")
@ApiModel("员工任职履历")
public class HrEmployeeJobHistory {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("员工ID")
    private Long employeeId;

    @TableField("entry_date")
    @ApiModelProperty("本次入职日期")
    private Date entryDate;

    @TableField("leave_date")
    @ApiModelProperty("本次离职日期")
    private Date leaveDate;

    @TableField("status")
    @ApiModelProperty("状态 1-在职 2-已离职")
    private Integer status;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

}
