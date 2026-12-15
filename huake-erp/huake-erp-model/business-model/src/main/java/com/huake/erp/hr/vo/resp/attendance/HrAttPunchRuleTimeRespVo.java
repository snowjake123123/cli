package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * APP 个人考勤规则工作时段，休息时段集合挂在所属工作时段中。
 *
 * @author lwk
 * @since 2026-09-24
 */
@Getter
@Setter
@ApiModel("APP个人考勤规则时段")
public class HrAttPunchRuleTimeRespVo {

    /**
     * 工作时段序号：1~3。
     */
    @ApiModelProperty("工作时段序号：1~3")
    private Integer segmentNo;

    /**
     * 上班时间。
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("上班时间")
    private Date onTime;

    /**
     * 下班时间。
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("下班时间")
    private Date offTime;

    /**
     * 下班时间是否跨日。
     */
    @ApiModelProperty("下班时间跨日：0否 1是")
    private Integer offNextDayFlag;

    /**
     * 本工作时段内的多个休息时段。
     */
    @ApiModelProperty("本工作时段内休息时段集合")
    private List<HrAttPunchRuleRestRespVo> rests;

    /**
     * 工作时段上班是否要求打卡。
     */
    @ApiModelProperty("上班需打卡：0否 1是，工作时段返回")
    private Integer onPunchFlag;

    /**
     * 工作时段上班最早可提前打卡分钟数。
     */
    @ApiModelProperty("上班最早可提前打卡分钟数，工作时段返回")
    private Integer onEarlyMinutes;

    /**
     * 工作时段迟到判定阈值分钟数。
     */
    @ApiModelProperty("上班迟到阈值分钟数，工作时段返回")
    private Integer onLateMinutes;

    /**
     * 工作时段上班缺卡窗口阈值分钟数。
     */
    @ApiModelProperty("上班缺卡阈值分钟数，工作时段返回")
    private Integer onAbsentMinutes;

    /**
     * 工作时段下班是否要求打卡。
     */
    @ApiModelProperty("下班需打卡：0否 1是，工作时段返回")
    private Integer offPunchFlag;

    /**
     * 工作时段下班最晚可延后打卡分钟数。
     */
    @ApiModelProperty("下班延后分钟数，工作时段返回")
    private Integer offDelayMinutes;

    /**
     * 工作时段提前下班超过该分钟数记早退，0表示早于应下班时间即记；单位分钟。
     */
    @ApiModelProperty("提前下班超过该分钟数记早退，0表示早于应下班时间即记，工作时段返回")
    private Integer offEarlyMinutes;

}
