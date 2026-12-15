package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.vo.UserIdName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 职级评估分页列表响应
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationRespVo", description = "职级评估分页列表响应")
public class HrGradeEvaluationRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("评估编号")
    private String evaluationCode;

    @ApiModelProperty("申请ID")
    private Long applicationId;

    @ApiModelProperty("源单单号")
    private String applicationCode;

    @ApiModelProperty("被评估人员工id")
    private Long employeeId;

    @ApiModelProperty("被评估人人员id")
    private Long employeeUserId;

    @ApiModelProperty("被评估人姓名")
    private String employeeName;

    @ApiModelProperty("评估得分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalScore;

    @ApiModelProperty("评估状态：0-未评估，1-评估中，2-审批中，3-已通过，4-未通过，5-已关闭")
    private Integer status;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("当前职级")
    private String currentLevel;

    @ApiModelProperty("目标职级")
    private String targetLevel;

    @ApiModelProperty("申请类型：1-晋升，2-降级，3-平调")
    private Integer applicationType;

    @ApiModelProperty("评估周期：1-年度，2-半年，3-季度，4-即时")
    private Integer evaluationCycle;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("待审核人")
    private String todoUser;

    @ApiModelProperty("评估负责人")
    private List<UserIdName> responsibles;

    @ApiModelProperty("可见性参数快照")
    private String enabledParams;

}
