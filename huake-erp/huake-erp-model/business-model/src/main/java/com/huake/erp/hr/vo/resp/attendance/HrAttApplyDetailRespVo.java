package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 考勤申请详情响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttApplyDetailRespVo", description = "考勤申请详情响应")
public class HrAttApplyDetailRespVo {

    @ApiModelProperty("申请ID")
    private Long id;

    @ApiModelProperty("员工头像")
    private String profilePhoto;

    @ApiModelProperty("申请类型")
    private Integer applyType;

    @ApiModelProperty("申请单号")
    private String billCode;

    @ApiModelProperty("申请人组织用户ID")
    private Long userId;

    @ApiModelProperty("申请人员工ID")
    private Long employeeId;

    @ApiModelProperty("申请人姓名")
    private String employeeName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门")
    private String deptName;

    @ApiModelProperty("申请摘要")
    private String summary;

    @ApiModelProperty("业务开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("业务结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("时长（分钟）")
    private Integer durationMinutes;

    @ApiModelProperty("申请原因")
    private String reason;

    @ApiModelProperty("业务状态")
    private Integer businessStatus;

    @ApiModelProperty("数据来源：1原生、2钉钉、3久火模板、4管理员")
    private Integer source;

    @ApiModelProperty("是否可编辑；仅本人原生草稿可编辑，已通过的本人产假在结束前至结束后第30个自然日内可发起修改审批，修改或取消审批中不可修改")
    private Boolean editable;

    @ApiModelProperty("提交流程状态")
    private Integer flowStatus;

    @ApiModelProperty("提交流程实例instId")
    private Long instanceId;

    @ApiModelProperty("取消流程状态")
    private Integer cancelFlowStatus;

    @ApiModelProperty("取消流程实例instId")
    private Long cancelInstanceId;

    @ApiModelProperty("取消原因")
    private String cancelReason;

    @ApiModelProperty("最终审批通过时间，用于附件维护窗口起算")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date approvedTime;

    @ApiModelProperty("申请附件")
    private List<BizFileResp> files;

    @ApiModelProperty("请假详情，仅请假申请返回")
    private HrAttLeaveApplyDetailRespVo leaveDetail;

    @ApiModelProperty("外出详情，仅外出申请返回")
    private HrAttOutApplyDetailRespVo outDetail;

    @ApiModelProperty("出差详情，仅出差申请返回")
    private HrAttTravelApplyDetailRespVo travelDetail;

    @ApiModelProperty("加班详情，仅加班申请返回")
    private HrAttOvertimeApplyDetailRespVo overtimeDetail;

    @ApiModelProperty("补卡详情，仅补卡申请返回")
    private HrAttPatchApplyDetailRespVo patchDetail;
}
