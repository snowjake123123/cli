package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 请假日期班次时刻查询参数。
 *
 * @author sunxk
 * @since 2026-09-29
 */
@Getter
@Setter
@ApiModel("请假日期班次时刻查询参数")
public class HrAttLeaveShiftTimeReqVo {

    @NotNull(message = "{NotNull.HrAttLeaveShiftTimeReqVo.startDate}")
    @ApiModelProperty("请假开始日期（yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @NotNull(message = "{NotNull.HrAttLeaveShiftTimeReqVo.startTimeType}")
    @ApiModelProperty("开始时段：1上午 2下午")
    private Integer startTimeType;

    @NotNull(message = "{NotNull.HrAttLeaveShiftTimeReqVo.endDate}")
    @ApiModelProperty("请假结束日期（yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @NotNull(message = "{NotNull.HrAttLeaveShiftTimeReqVo.endTimeType}")
    @ApiModelProperty("结束时段：1上午 2下午")
    private Integer endTimeType;
}
