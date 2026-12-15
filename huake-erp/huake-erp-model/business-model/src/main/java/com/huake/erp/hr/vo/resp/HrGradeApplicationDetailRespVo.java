package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 职级申请详情响应
 *
 * @author lwk
 * @since 2026-07-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeApplicationDetailRespVo", description = "职级申请详情响应")
public class HrGradeApplicationDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("申请编号")
    private String applicationCode;

    @ApiModelProperty("职级档案ID")
    private Long archiveId;

    @ApiModelProperty("申请类型：1-晋升，2-降级，3-平调")
    private Integer applicationType;

    @ApiModelProperty("评估周期：1-年度，2-半年，3-季度，4-即时")
    private Integer evaluationCycle;

    @ApiModelProperty("窗口期天数（null表示无窗口期选项，仅年度/半年/季度时有效）")
    private Integer windowDays;

    @ApiModelProperty("职级调整要求：1-有窗口期且要求调整，2-仅要求调整，null-不要求调整")
    private Integer requireAdjust;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("申请原因")
    private String applicationReason;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("申请人ID")
    private Long employeeId;

    @ApiModelProperty("申请人姓名")
    private String employeeName;

    @ApiModelProperty("员工编码")
    private String employeeCode;

    @ApiModelProperty("申请人用户ID")
    private Long employeeUserId;

    @ApiModelProperty("直属主管ID")
    private Long directManagerId;

    @ApiModelProperty("分属主管ID")
    private Long subManagerId;

    @ApiModelProperty("员工状态：1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工")
    private Integer employeeStatus;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("司龄")
    private String serviceYears;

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

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("关键维度列表（source区分来源：1-通用标准，2-岗位标准）")
    private List<HrGradeApplicationStandardVo> dimensions;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty("职级动态时间线")
    private List<HrGradeArchiveTimelineVo> timeline;
}
