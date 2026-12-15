package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 班次时段请求。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次时段请求")
public class HrAttShiftSegmentReqVo {

    @NotNull(message = "{NotNull.HrAttShiftSegmentReqVo.segmentNo}")
    @ApiModelProperty("时段序号，1~3")
    private Integer segmentNo;

    @NotNull(message = "{NotNull.HrAttShiftSegmentReqVo.onTime}")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("上班时间（HH:mm）")
    private Date onTime;

    @NotNull(message = "{NotNull.HrAttShiftSegmentReqVo.offTime}")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("下班时间（HH:mm）")
    private Date offTime;

    @ApiModelProperty("下班时间跨日：0否 1是")
    private Integer offNextDayFlag;

    @ApiModelProperty("上班需打卡：0否 1是")
    private Integer onPunchFlag;

    @ApiModelProperty("上班最早可提前打卡（分钟），0~360")
    private Integer onEarlyMinutes;

    @ApiModelProperty("上班晚于该分钟数记为迟到，0~240")
    private Integer onLateMinutes;

    @ApiModelProperty("上班晚于该分钟数记为缺卡，1~360")
    private Integer onAbsentMinutes;

    @ApiModelProperty("下班需打卡：0否 1是")
    private Integer offPunchFlag;

    @ApiModelProperty("下班最晚可延后打卡（分钟），0~600")
    private Integer offDelayMinutes;

    /**
     * 提前下班超过该分钟数记早退，0表示早于应下班时间即记；单位分钟，0~240。
     */
    @ApiModelProperty("提前下班超过该分钟数记早退，0~240，0表示早于应下班时间即记")
    private Integer offEarlyMinutes;
}
