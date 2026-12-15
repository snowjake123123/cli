package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * PC 考勤统计趋势点。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("PC考勤统计趋势点")
public class HrAttStatTrendRespVo {

    @ApiModelProperty("周期标识：日为日期、周为周一日期、月为月份")
    private String periodKey;

    @ApiModelProperty("统计周期开始日")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date periodStart;

    @ApiModelProperty("统计周期结束日")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date periodEnd;

    @ApiModelProperty("周期有效出勤小时")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalAttendanceHours;

    @ApiModelProperty("实际出勤人天")
    private Long attendancePersonDays;

    @ApiModelProperty("平均工时小时")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageAttendanceHours;

    @ApiModelProperty("指标是否可用")
    private Boolean available;
}
