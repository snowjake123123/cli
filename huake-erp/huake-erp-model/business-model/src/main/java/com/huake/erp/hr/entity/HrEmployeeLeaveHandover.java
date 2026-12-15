package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 离职交接人
 *
 * @author lwk
 * @since 2026-05-18
 */
@Data
@TableName("hr_employee_leave_handover")
@ApiModel("员工离职交接人")
public class HrEmployeeLeaveHandover implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("leave_apply_id")
    @ApiModelProperty("离职申请ID")
    private Long leaveApplyId;

    @TableField("handover_employee_id")
    @ApiModelProperty("交接员工ID")
    private Long handoverEmployeeId;

    @TableField("handover_employee_name")
    @ApiModelProperty("交接员工姓名")
    private String handoverEmployeeName;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
