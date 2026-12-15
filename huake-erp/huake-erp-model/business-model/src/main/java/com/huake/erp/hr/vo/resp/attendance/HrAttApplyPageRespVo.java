package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤申请分页响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttApplyPageRespVo", description = "考勤申请分页响应")
public class HrAttApplyPageRespVo {

    @ApiModelProperty("申请ID")
    private Long id;

    @ApiModelProperty("员工头像")
    private String profilePhoto;

    @ApiModelProperty("申请类型")
    private Integer applyType;

    @ApiModelProperty("申请单号")
    private String billCode;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("申请人")
    private String employeeName;

    @ApiModelProperty("部门")
    private String deptName;

    @ApiModelProperty("申请摘要")
    private String summary;

    @ApiModelProperty("申请开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("申请结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("申请时长（分钟）")
    private Integer durationMinutes;

    @ApiModelProperty("时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("请假时长展示快照；半天制按天显示，例如2天、0.5天或4小时")
    private String durationText;

    @ApiModelProperty("业务状态")
    private Integer businessStatus;

    @ApiModelProperty("是否可编辑；仅本人原生草稿可编辑，已通过的本人产假在结束前至结束后第30个自然日内可发起修改审批，修改或取消审批中不可修改")
    private Boolean editable;

    @JsonIgnore
    @ApiModelProperty(value = "产假修改流程状态（内部计算字段）", hidden = true)
    private Integer modifyFlowStatus;

    @ApiModelProperty("提交流程状态")
    private Integer flowStatus;

    @ApiModelProperty("取消流程状态")
    private Integer cancelFlowStatus;

    @ApiModelProperty("数据来源")
    private Integer source;

    @ApiModelProperty("申请原因")
    private String reason;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("请假类型ID")
    private Long leaveTypeId;

    @ApiModelProperty("请假类型名称快照")
    private String leaveTypeName;

    @ApiModelProperty("外出类型")
    private Integer outType;

    @ApiModelProperty("外出类型名称快照")
    private String outTypeName;

    @ApiModelProperty("外出时长换算单位，固定60分钟为1小时")
    private Integer outUnitMinutes;

    @ApiModelProperty("外出时长展示快照，例如4小时")
    private String outDurationText;

    @ApiModelProperty("出差时长展示快照，单位为天，例如2天、2.5天")
    private String travelDurationText;

    @ApiModelProperty("出差开始时间，取最早行程段，例如2026-09-01 上午")
    private String travelStartTimeText;

    @ApiModelProperty("出差结束时间，取最晚行程段，例如2026-09-02 下午")
    private String travelEndTimeText;

    @ApiModelProperty("加班日期类型")
    private Integer overtimeDateType;

    /**
     * 钉钉加班类型原文，钉钉来源优先展示，旧数据为空时按日期类型兜底。
     */
    @ApiModelProperty("钉钉加班类型名称；钉钉来源优先展示")
    private String overtimeTypeName;

    @ApiModelProperty("加班有效时长展示快照，按规则显示天、小时或混合单位")
    private String overtimeDurationText;

    @ApiModelProperty("补卡异常日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date patchTargetDate;

    @ApiModelProperty("补卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date patchTime;

}
