package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 员工离职申请
 *
 * @author lwk
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("hr_employee_leave_apply")
@ApiModel("员工离职申请")
public class HrEmployeeLeaveApply extends BaseModel {

    @Serial
    private static final long serialVersionUID = -5022463569718277271L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("code")
    @ApiModelProperty("单据编号")
    private String code;

    @TableField("bill_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;

    @TableField("employee_id")
    @ApiModelProperty("员工ID")
    private Long employeeId;

    @TableField("employee_name")
    @ApiModelProperty("员工姓名")
    private String employeeName;

    @TableField("employee_type")
    @ApiModelProperty("员工类型")
    private Integer employeeType;

    @TableField("employee_status")
    @ApiModelProperty("离职前员工状态")
    private Integer employeeStatus;

    @TableField("leave_status")
    @ApiModelProperty("离职状态")
    private Integer leaveStatus;

    @TableField("leave_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("离职日期")
    private Date leaveDate;

    @TableField("dept_id")
    @ApiModelProperty("部门ID")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("部门名称")
    private String deptName;

    @TableField("post_id")
    @ApiModelProperty("岗位ID")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("岗位名称")
    private String postName;

    @TableField("leave_reason")
    @ApiModelProperty("离职原因，存储文本")
    private String leaveReason;

    @TableField("reason_detail")
    @ApiModelProperty("离职原因详情，存储文本")
    private String reasonDetail;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("instance_id")
    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @TableField("flow_status")
    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    /**
     * 最近一次成功提交时间，重新提交时更新。
     */
    @TableField("submit_time")
    @ApiModelProperty("最近一次成功提交时间")
    private Date submitTime;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    private String createName;
}
