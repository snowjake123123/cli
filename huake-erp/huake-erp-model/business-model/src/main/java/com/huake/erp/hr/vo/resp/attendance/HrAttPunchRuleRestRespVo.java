package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * APP 个人考勤规则工作时段内的休息时段。
 *
 * @author lwk
 * @since 2026-09-24
 */
@Getter
@Setter
@ApiModel("APP个人考勤规则休息时段")
public class HrAttPunchRuleRestRespVo {

    /**
     * 休息时段序号。
     */
    @ApiModelProperty("休息时段序号：1~3")
    private Integer restNo;

    /**
     * 休息开始时间。
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息开始时间")
    private Date startTime;

    /**
     * 休息结束时间。
     */
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息结束时间")
    private Date endTime;

    /**
     * 休息结束时间是否跨日。
     */
    @ApiModelProperty("休息结束跨日：0否 1是")
    private Integer endNextDayFlag;

    /**
     * 休息是否计入工作时长。
     */
    @ApiModelProperty("计入工作时长：0否 1是")
    private Integer countWorkFlag;
}
