package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 班次晚走次日晚到规则请求。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次晚走次日晚到规则请求")
public class HrAttShiftLateArrivalReqVo {

    @NotNull(message = "{NotNull.HrAttShiftLateArrivalReqVo.lateStayHours}")
    @ApiModelProperty("下班晚走A（小时），0.5~12，按0.5递增")
    private BigDecimal lateStayHours;

    @NotNull(message = "{NotNull.HrAttShiftLateArrivalReqVo.nextDayLateHours}")
    @ApiModelProperty("次日可晚到B（小时），0.5~8，按0.5递增")
    private BigDecimal nextDayLateHours;
}
