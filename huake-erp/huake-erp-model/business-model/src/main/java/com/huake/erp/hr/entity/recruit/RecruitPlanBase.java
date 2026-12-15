package com.huake.erp.hr.entity.recruit;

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
 * 招聘计划基本信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_plan_base")
@ApiModel("招聘计划基本信息表")
public class RecruitPlanBase extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1756783505873797737L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划主键id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("计划编码")
    private String code;

    @TableField("status")
    @ApiModelProperty("计划状态")
    private Integer status;

    @TableField("flow_status")
    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @TableField("instance_id")
    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @TableField("applicant_id")
    @ApiModelProperty("申请人id")
    private Long applicantId;

    @TableField("applicant_name")
    @ApiModelProperty("申请人姓名")
    private String applicantName;

    @TableField("applicant_dept_id")
    @ApiModelProperty("申请部门id")
    private Long applicantDeptId;

    @TableField("applicant_dept")
    @ApiModelProperty("申请部门")
    private String applicantDept;

    @TableField("post_id")
    @ApiModelProperty("职位id")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("职位名称")
    private String postName;

    @TableField("recruit_num")
    @ApiModelProperty("招聘人数")
    private Integer recruitNum;

    @TableField("demand_type")
    @ApiModelProperty("需求类型")
    private Integer demandType;

    @TableField("priority")
    @ApiModelProperty("优先级")
    private Integer priority;

    @TableField("start_time")
    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @TableField("plan_end_time")
    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndTime;

    @TableField("actual_end_time")
    @ApiModelProperty("实际结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndTime;

    @TableField("principal_id")
    @ApiModelProperty("负责人id")
    private Long principalId;

    @TableField("principal_name")
    @ApiModelProperty("负责人姓名")
    private String principalName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
