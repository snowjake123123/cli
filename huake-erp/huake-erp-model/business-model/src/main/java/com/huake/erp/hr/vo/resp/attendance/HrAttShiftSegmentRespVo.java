package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 班次时段响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次时段响应")
public class HrAttShiftSegmentRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @FieldName("时段序号")
    @ApiModelProperty("时段序号")
    private Integer segmentNo;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @FieldName("上班时间")
    @ApiModelProperty("上班时间")
    private Date onTime;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @FieldName("下班时间")
    @ApiModelProperty("下班时间")
    private Date offTime;

    @FieldName("下班时间跨日")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("下班时间跨日：0否 1是")
    private Integer offNextDayFlag;

    @FieldName("上班需打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("上班需打卡：0否 1是")
    private Integer onPunchFlag;

    @FieldName("上班最早可提前打卡（分钟）")
    @ApiModelProperty("上班最早可提前打卡（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer onEarlyMinutes;

    @FieldName("上班晚于该分钟数记为迟到")
    @ApiModelProperty("上班晚于该分钟数记为迟到")
    @HrAttLogValue(unit = "分钟")
    private Integer onLateMinutes;

    @FieldName("上班晚于该分钟数记为缺卡")
    @ApiModelProperty("上班晚于该分钟数记为缺卡")
    @HrAttLogValue(unit = "分钟")
    private Integer onAbsentMinutes;

    @FieldName("下班需打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("下班需打卡：0否 1是")
    private Integer offPunchFlag;

    @FieldName("下班最晚可延后打卡（分钟）")
    @ApiModelProperty("下班最晚可延后打卡（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer offDelayMinutes;

    /**
     * 提前下班超过该分钟数记早退，0表示早于应下班时间即记；单位分钟。
     */
    @FieldName("提前下班超过该分钟数记早退")
    @ApiModelProperty("提前下班超过该分钟数记早退，0表示早于应下班时间即记")
    @HrAttLogValue(unit = "分钟")
    private Integer offEarlyMinutes;
}
