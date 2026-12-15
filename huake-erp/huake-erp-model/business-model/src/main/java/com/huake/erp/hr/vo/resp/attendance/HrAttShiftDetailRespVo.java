package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 班次详情响应（含时段、休息时段、晚走次日晚到规则）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次详情响应")
public class HrAttShiftDetailRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @FieldName("班次名称")
    @ApiModelProperty("班次名称")
    private String shiftName;

    @FieldName("日期类型")
    @HrAttLogValue(options = {"1=工作日", "2=休息日"})
    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    @FieldName("班次类型")
    @HrAttLogValue(options = {"1=固定时间班次", "2=弹性时间班次"})
    @ApiModelProperty("班次类型：1固定时间班次 2弹性时间班次")
    private Integer shiftType;

    @FieldName("设置工作时段内休息")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("设置工作时段内休息：0否 1是")
    private Integer restInWorkFlag;

    @FieldName("晚走次日晚到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("晚走次日晚到：0否 1是")
    private Integer lateStayFlag;

    @FieldName("工作时长（分钟）")
    @ApiModelProperty("工作时长（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer workMinutes;

    @FieldName("启用严重迟到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("启用严重迟到：0否 1是")
    private Integer severeLateFlag;

    @FieldName("严重迟到阈值（分钟）")
    @ApiModelProperty("严重迟到阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer severeLateMinutes;

    @FieldName("启用旷工迟到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("启用旷工迟到：0否 1是")
    private Integer absentLateFlag;

    @FieldName("旷工迟到阈值（分钟）")
    @ApiModelProperty("旷工迟到阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer absentLateMinutes;

    @FieldName("弹性：上班最多可晚到（分钟）")
    @ApiModelProperty("弹性：上班最多可晚到（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer flexLateMinutes;

    @FieldName("弹性：下班最多可早走（分钟）")
    @ApiModelProperty("弹性：下班最多可早走（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer flexEarlyMinutes;

    @ApiModelProperty("版本号")
    private Integer versionNo;

    @ApiModelProperty("是否系统初始化默认班次：0否 1是")
    private Integer defaultFlag;

    @FieldName("上下班时段列表")
    @ApiModelProperty("上下班时段列表")
    private List<HrAttShiftSegmentRespVo> segments;

    @FieldName("休息时段列表")
    @ApiModelProperty("休息时段列表")
    private List<HrAttShiftRestRespVo> rests;

    @FieldName("晚走次日晚到规则列表")
    @ApiModelProperty("晚走次日晚到规则列表")
    private List<HrAttShiftLateArrivalRespVo> lateArrivals;
}
