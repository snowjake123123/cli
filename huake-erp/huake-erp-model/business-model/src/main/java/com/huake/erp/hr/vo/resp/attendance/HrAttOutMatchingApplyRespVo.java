package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * APP 签到页「覆盖此刻的已通过外出申请」匹配结果（一张申请一条）。
 *
 * <p>PRD 工作签到-APP §3.1：已通过、未取消（含排除取消审批中）、覆盖当前时刻；
 * 无匹配返回空列表，前端提示可独立签到；多张时由前端单选，不自动合并。</p>
 *
 * @author lwk
 * @since 2026-09-28
 */
@Getter
@Setter
@ApiModel("APP签到页匹配外出申请")
public class HrAttOutMatchingApplyRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("外出申请ID，提交签到时回传 outApplyId")
    private Long outApplyId;

    @ApiModelProperty("申请单号")
    private String billCode;

    @ApiModelProperty("外出类型名称快照（如：客户拜访）")
    private String outTypeName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("申请开始时间")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("申请结束时间")
    private Date endTime;

    @ApiModelProperty("申请时长文案，如：8小时 / 1小时30分")
    private String durationText;

    @ApiModelProperty("该申请的拜访行（对象选择器第一优先级；无拜访行为空数组）")
    private List<HrAttOutVisitRowRespVo> visitRows;
}
