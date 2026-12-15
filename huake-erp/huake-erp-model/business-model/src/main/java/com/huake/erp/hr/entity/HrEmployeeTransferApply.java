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
 * 员工调动申请
 *
 * @author lwk
 * @since 2026-05-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("hr_employee_transfer_apply")
@ApiModel("员工调动申请")
public class HrEmployeeTransferApply extends BaseModel {

    @Serial
    private static final long serialVersionUID = 8067090776394026540L;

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

    @TableField("transfer_type")
    @ApiModelProperty("调动类型")
    private Integer transferType;

    @TableField("effect_status")
    @ApiModelProperty("生效状态,1:待生效，2已生效")
    private Integer effectStatus;

    @TableField("effect_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("生效日期")
    private Date effectDate;

    @TableField("dept_id")
    @ApiModelProperty("调前部门ID")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("调前部门名称")
    private String deptName;

    @TableField("post_id")
    @ApiModelProperty("调前岗位ID")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("调前岗位名称")
    private String postName;

    @TableField("after_dept_id")
    @ApiModelProperty("调后部门ID")
    private Long afterDeptId;

    @TableField("after_dept_name")
    @ApiModelProperty("调后部门名称")
    private String afterDeptName;

    @TableField("after_post_id")
    @ApiModelProperty("调后岗位ID")
    private Long afterPostId;

    @TableField("after_post_name")
    @ApiModelProperty("调后岗位名称")
    private String afterPostName;

    @TableField("reason")
    @ApiModelProperty("调动事由")
    private String reason;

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
