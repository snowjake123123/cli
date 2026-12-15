package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 考勤组工作周请求。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组工作周请求")
public class HrAttGroupWorkdayReqVo {

    @NotNull(message = "{NotNull.HrAttGroupWorkdayReqVo.weekDay}")
    @ApiModelProperty("星期：1周一 2周二 3周三 4周四 5周五 6周六 7周日")
    private Integer weekDay;

    @NotNull(message = "{NotNull.HrAttGroupWorkdayReqVo.dateType}")
    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    @ApiModelProperty("引用班次ID（hr_att_shift.id，工作日必填）")
    private Long shiftId;
}
