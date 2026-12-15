package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * PC 考勤统计顶部指标响应。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("PC考勤统计顶部指标")
public class HrAttStatOverviewRespVo {
    @ApiModelProperty("打卡人员日数")
    private Long punchedCount;
    @ApiModelProperty("应出勤人员日数")
    private Long dueCount;
    @ApiModelProperty("正常人员日数")
    private Long normalCount;
    @ApiModelProperty("正常率资格分母")
    private Long normalRateDenominator;
    @ApiModelProperty("正常率百分比；分母为零时为空")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal normalRate;
    @ApiModelProperty("异常人员日数")
    private Long abnormalCount;
    @ApiModelProperty("周期有效出勤小时")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal totalAttendanceHours;
    @ApiModelProperty("实际出勤人天")
    private Long attendancePersonDays;
    @ApiModelProperty("平均工时小时；分母为零时为空")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageAttendanceHours;
    @ApiModelProperty("平均工时指标是否可用")
    private Boolean averageAvailable;
    @ApiModelProperty("统计数据更新时间")
    private Date dataUpdateTime;
}
