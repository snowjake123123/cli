package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.entity.HrGradeEvaluationMember;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * 职级评估详情响应
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeEvaluationDetailRespVo", description = "职级评估详情响应")
public class HrGradeEvaluationDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("评估编号")
    private String evaluationCode;

    @ApiModelProperty("申请ID")
    private Long applicationId;

    @ApiModelProperty("申请编号")
    private String applicationCode;

    @ApiModelProperty("最终评估总分")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalScore;

    @ApiModelProperty("通过线")
    private BigDecimal passLine;

    @ApiModelProperty("状态：0-未评估，1-评估中，2-审批中，3-已通过，4-未通过，5-已关闭")
    private Integer status;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @ApiModelProperty("分制类型（评估生成时冻结）：1-5分制，2-自定义分制")
    private Integer scoreType;

    @ApiModelProperty("总分值（评估生成时冻结）：5分制存5，自定义分制存用户配置值")
    private BigDecimal customTotalScore;

    @ApiModelProperty("被评估人ID")
    private Long employeeId;

    @ApiModelProperty("被评估人姓名")
    private String employeeName;

    @ApiModelProperty("被评估人用户ID")
    private Long employeeUserId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("当前职级ID")
    private Long currentLevelId;

    @ApiModelProperty("当前职级代码")
    private String currentLevelFullMark;

    @ApiModelProperty("当前职级名称")
    private String currentLevelName;

    @ApiModelProperty("目标职级ID")
    private Long targetLevelId;

    @ApiModelProperty("目标职级代码")
    private String targetLevelFullMark;

    @ApiModelProperty("目标职级名称")
    private String targetLevelName;

    @ApiModelProperty("申请类型：1-晋升，2-降级，3-平调")
    private Integer applicationType;

    @ApiModelProperty("评估周期：1-年度，2-半年，3-季度，4-即时")
    private Integer evaluationCycle;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("司龄")
    private String serviceYears;

    @ApiModelProperty("申请原因")
    private String applicationReason;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("评估委员会成员列表")
    private List<HrGradeEvaluationMember> members;

    @ApiModelProperty("评分明细（当前用户的评分）")
    private List<HrGradeEvaluationScoreVo> scores;

    @ApiModelProperty("决策（当前用户的决策）")
    private HrGradeEvaluationDecisionVo decision;

    @ApiModelProperty("评估记录")
    private List<HrGradeEvaluationRecordRespVo> records;

    @ApiModelProperty("关键维度列表（source区分来源：1-通用标准，2-岗位标准）")
    private List<HrGradeApplicationStandardVo> dimensions;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty("当前登录人是否已经评分")
    private Boolean hasScore;

    @ApiModelProperty("当前登录人是否评估负责人及上级")
    private Boolean hasAuthResponsible;

    @ApiModelProperty("可见性参数快照JSON数组")
    private String enabledParams;

    @ApiModelProperty("当前登录人是否为被评估人")
    private Boolean hasApplicant;

    @ApiModelProperty("当前登录人是否为评委")
    private Boolean hasCommittee;

    @ApiModelProperty("当前登录人是否可查看评估总分")
    private Boolean canSeeTotalScore;

    @ApiModelProperty("当前登录人是否可查看评估总分")
    private Boolean canSeeOthersRecords;
}
