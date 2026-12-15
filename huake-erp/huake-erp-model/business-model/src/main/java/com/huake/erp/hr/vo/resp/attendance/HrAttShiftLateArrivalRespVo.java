package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 班次晚走次日晚到规则响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次晚走次日晚到规则响应")
public class HrAttShiftLateArrivalRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @FieldName("下班晚走A（小时）")
    @ApiModelProperty("下班晚走A（小时）")
    @HrAttLogValue(unit = "小时")
    private BigDecimal lateStayHours;

    @FieldName("次日可晚到B（小时）")
    @ApiModelProperty("次日可晚到B（小时）")
    @HrAttLogValue(unit = "小时")
    private BigDecimal nextDayLateHours;

    @FieldName("排序号")
    @ApiModelProperty("排序号")
    private Integer sortNo;
}
