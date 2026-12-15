package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-04-01
 */
@Data
@TableName("hr_employee_file_job")
@ApiModel("员工档案-工作信息")
public class HrEmployeeFileJob {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联员工基础信息ID")
    private Long employeeId;

    @TableField("work_phone")
    @ApiModelProperty("工作电话")
    private String workPhone;

    @TableField("work_email")
    @ApiModelProperty("工作邮箱")
    private String workEmail;

    @TableField("entry_date")
    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @TableField("probation_period")
    @ApiModelProperty("试用期时长：无试用期、1个月、2个月、3个月、4个月、5个月、6个月、其他")
    private String probationPeriod;

    @TableField("plan_regular_date")
    @ApiModelProperty("计划转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planRegularDate;

    @TableField("regular_date")
    @ApiModelProperty("实际转正日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date regularDate;

    @TableField("work_address")
    @ApiModelProperty("工作地点")
    private String workAddress;

    @TableField("employee_type")
    @ApiModelProperty("员工类型：1-全职 2-兼职 3-实习 4-劳务派遣 5-外包 6-退休返聘 8-顾问 9-其他")
    private Integer employeeType;

    @TableField("employee_status")
    @ApiModelProperty("员工状态：1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工")
    private Integer employeeStatus;

    @TableField("leave_date")
    @ApiModelProperty("离职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date leaveDate;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}