package com.huake.erp.hr.vo.resp.recruit;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString
@ApiModel("分页列表")
public class RecruitPlanPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -7452204934764222761L;

    @ApiModelProperty("计划主键id")
    private Long id;

    @ApiModelProperty("计划编码")
    private String code;

    @ApiModelProperty("职位id")
    private Long postId;

    @ApiModelProperty("职位名称")
    private String postName;

    @ApiModelProperty("招聘人数")
    private Integer recruitNum;

    @ApiModelProperty("计划状态")
    private Integer status;

    @ApiModelProperty("优先级")
    private Integer priority;

    @ApiModelProperty("申请人id")
    private Long applicantId;

    @ApiModelProperty("申请人姓名")
    private String applicantName;

    @ApiModelProperty("申请部门id")
    private Long applicantDeptId;

    @ApiModelProperty("申请部门")
    private String applicantDept;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndTime;

    @ApiModelProperty("实际结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndTime;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("负责人id")
    private Long principalId;

}
