package com.huake.erp.hr.vo.req.recruit;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-27
 */
@Getter
@Setter
@ToString
@ApiModel("招聘计划基本信息")
public class RecruitPlanBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1525086465316406142L;

    @ApiModelProperty("计划编码")
    private String code;

    @NotNull(message = "{NotNull.RecruitPlanBaseVo.status}")
    @ApiModelProperty("计划状态")
    private Integer status;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("申请人id")
    @NotNull(message = "{NotNull.RecruitPlanBaseVo.applicantId}")
    private Long applicantId;

    @ApiModelProperty("申请人姓名")
    @NotBlank(message = "{NotBlank.RecruitPlanBaseVo.applicantName}")
    private String applicantName;

    @ApiModelProperty("用人部门id")
    @NotNull(message = "{NotNull.RecruitPlanBaseVo.applicantDeptId}")
    private Long applicantDeptId;

    @ApiModelProperty("用人部门")
    @NotBlank(message = "{NotBlank.RecruitPlanBaseVo.applicantDept}")
    private String applicantDept;

    @ApiModelProperty("岗位id")
    @NotNull(message = "{NotNull.RecruitPlanBaseVo.postId}")
    private Long postId;

    @ApiModelProperty("岗位名称")
    @NotBlank(message = "{NotBlank.RecruitPlanBaseVo.postName}")
    private String postName;

    @ApiModelProperty("招聘人数")
    @NotNull(message = "{NotNull.RecruitPlanBaseVo.recruitNum}")
    private Integer recruitNum;

    @ApiModelProperty("需求类型")
    private Integer demandType;

    @ApiModelProperty("优先级")
    private Integer priority;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(message = "{NotNull.RecruitPlanBaseVo.planEndTime}")
    private Date planEndTime;

    @ApiModelProperty("实际结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndTime;

    @ApiModelProperty("负责人id")
    private Long principalId;

    @ApiModelProperty("负责人姓名")
    private String principalName;

}
