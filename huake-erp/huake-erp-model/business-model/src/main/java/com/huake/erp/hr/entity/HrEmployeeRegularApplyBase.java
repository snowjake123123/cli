package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 员工转正申请表
 *
 * @author jiangzc
 * @since 2026-05-19
 */
@Data
@TableName("hr_employee_regular_apply_base")
@ApiModel(value = "HrEmployeeRegularApplyBase对象", description = "员工转正申请表")
public class HrEmployeeRegularApplyBase extends BaseModel {

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("regular_code")
    @ApiModelProperty("转正单据编号")
    private String regularCode;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    private Date billDate;

    @TableField("flow_status")
    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    /**
     * 最近一次成功提交时间，重新提交时更新。
     */
    @TableField("submit_time")
    @ApiModelProperty("最近一次成功提交时间")
    private Date submitTime;

    @TableField("instance_id")
    @ApiModelProperty("审核流程实例ID")
    private Long instanceId;

    @TableField("employee_id")
    @ApiModelProperty("员工ID")
    private Long employeeId;

    @TableField("employee_name")
    @ApiModelProperty("员工姓名")
    private String employeeName;

    @TableField("level_code")
    @ApiModelProperty("职级代码（预留字段）")
    private String levelCode;

    @TableField("regular_status")
    @ApiModelProperty("转正状态 1-待转正 2-已转正")
    private Integer regularStatus;

    @TableField("dept_id")
    @ApiModelProperty("部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("所属部门")
    private String deptName;

    @TableField("post_id")
    @ApiModelProperty("岗位id")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 8-顾问 9-其他")
    private Integer employeeType;

    @TableField("entry_date")
    @ApiModelProperty("入职日期")
    private Date entryDate;

    @TableField("plan_regular_date")
    @ApiModelProperty("计划转正日期")
    private Date planRegularDate;

    @TableField("probation_period")
    @ApiModelProperty("试用期")
    private String probationPeriod;

    @TableField("apply_regular_date")
    @ApiModelProperty("申请转正日期")
    private Date applyRegularDate;

    @TableField("regular_reason")
    @ApiModelProperty("转正事由")
    private String regularReason;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
