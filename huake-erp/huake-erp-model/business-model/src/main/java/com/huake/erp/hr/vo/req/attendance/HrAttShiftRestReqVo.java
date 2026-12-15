package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 班次休息时段请求。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次休息时段请求")
public class HrAttShiftRestReqVo {

    @NotNull(message = "{NotNull.HrAttShiftRestReqVo.restNo}")
    @ApiModelProperty("休息时段序号，1~3")
    private Integer restNo;

    @NotNull(message = "{NotNull.HrAttShiftRestReqVo.startTime}")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息开始时间（HH:mm）")
    private Date startTime;

    @NotNull(message = "{NotNull.HrAttShiftRestReqVo.endTime}")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息结束时间（HH:mm）")
    private Date endTime;

    @ApiModelProperty("休息结束跨日：0否 1是")
    private Integer endNextDayFlag;

    @ApiModelProperty("计入工作时长：0否 1是")
    private Integer countWorkFlag;
}
