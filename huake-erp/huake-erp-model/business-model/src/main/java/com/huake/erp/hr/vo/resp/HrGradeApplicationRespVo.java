package com.huake.erp.hr.vo.resp;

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
 * 职级申请分页列表响应
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeApplicationRespVo", description = "职级申请分页列表响应")
public class HrGradeApplicationRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("申请编号")
    private String applicationCode;

    @ApiModelProperty("职级档案ID")
    private Long archiveId;

    @ApiModelProperty("申请人ID")
    private Long employeeId;

    @ApiModelProperty("申请人姓名")
    private String employeeName;

    @ApiModelProperty("申请人用户ID")
    private Long employeeUserId;

    @ApiModelProperty("员工编码")
    private String employeeCode;

    @ApiModelProperty("员工状态：1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工")
    private Integer employeeStatus;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("申请类型：1-晋升，2-降级，3-平调")
    private Integer applicationType;

    @ApiModelProperty("当前职级代码")
    private String currentLevel;

    @ApiModelProperty("目标职级代码")
    private String targetLevel;

    @ApiModelProperty("评估周期：1-年度，2-半年，3-季度，4-即时")
    private Integer evaluationCycle;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("案例说明")
    private String caseDescription;

    @ApiModelProperty("申请原因")
    private String applicationReason;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("待审核人")
    private String todoUser;
}
