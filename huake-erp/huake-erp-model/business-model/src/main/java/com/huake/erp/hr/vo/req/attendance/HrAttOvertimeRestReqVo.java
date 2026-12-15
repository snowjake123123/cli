package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 加班固定休息时段请求。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班固定休息时段请求")
public class HrAttOvertimeRestReqVo {

    @NotNull(message = "{NotNull.HrAttOvertimeRestReqVo.startTime}")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息开始时间（HH:mm）")
    private Date startTime;

    @NotNull(message = "{NotNull.HrAttOvertimeRestReqVo.endTime}")
    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息结束时间（HH:mm）")
    private Date endTime;

    @ApiModelProperty("结束跨日：0否 1是")
    private Integer endNextDayFlag;
}
