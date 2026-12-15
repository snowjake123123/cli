package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.List;

/**
 * Web和App共用的本人月统计。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("Web和App共用的本人月统计")
public class HrAttMyMonthSummaryRespVo {

    /**
     * 有实际出勤分钟的天数；含外部不可靠工时为空。
     */
    @ApiModelProperty("有实际出勤分钟的天数；含外部不可靠工时为空")
    private Integer attendanceDays;

    /**
     * 沿用考勤统计口径的应出勤天数。
     */
    @ApiModelProperty("沿用考勤统计口径的应出勤天数")
    private Integer dueDays;

    /**
     * 平均出勤工时（小时）；出勤分钟为空按0累计，无实际出勤时为空。
     */
    @ApiModelProperty("平均出勤工时（小时）；出勤分钟为空按0累计，无实际出勤时为空")
    private BigDecimal averageAttendanceHours;

    /**
     * 已保存休息日和节假日天数。
     */
    @ApiModelProperty("已保存休息日和节假日天数")
    private Integer restDays;

    /**
     * 普通迟到次数，不含严重和旷工迟到。
     */
    @ApiModelProperty("普通迟到次数，不含严重和旷工迟到")
    private Integer lateCount;

    /**
     * 严重迟到次数。
     */
    @ApiModelProperty("严重迟到次数")
    private Integer severeLateCount;

    /**
     * 旷工迟到次数。
     */
    @ApiModelProperty("旷工迟到次数")
    private Integer absentLateCount;

    /**
     * 早退次数。
     */
    @ApiModelProperty("早退次数")
    private Integer earlyLeaveCount;

    /**
     * 缺卡次数。
     */
    @ApiModelProperty("缺卡次数")
    private Integer missingCount;

    /**
     * 有效外勤打卡事实条数。
     */
    @ApiModelProperty("有效外勤打卡事实条数")
    private Long fieldPunchCount;

    /**
     * 有效补卡事实条数。
     */
    @ApiModelProperty("有效补卡事实条数")
    private Long patchCount;

    /**
     * 已知加班小时小计，保留两位小数。全部未知时为空。
     */
    @ApiModelProperty("已知加班小时小计，全部未知时为空")
    private BigDecimal overtimeHours;

    /**
     * 月统计区间内是否存在未知的加班时长。
     */
    @ApiModelProperty("加班月总计是否不完整，为 true 时显示指标不可用")
    private boolean overtimeIncomplete;

    /**
     * 已知外出小时小计，保留两位小数。全部未知时为空。
     */
    @ApiModelProperty("已知外出小时小计，全部未知时为空")
    private BigDecimal outHours;

    /**
     * 月统计区间内是否存在未知的外出时长。
     */
    @ApiModelProperty("外出月总计是否不完整，为 true 时显示指标不可用")
    private boolean outIncomplete;

    /**
     * 原生出差半日统计与已知来源天数的小计。全部未知时为空。
     */
    @ApiModelProperty("已知出差天数小计，全部未知时为空")
    private BigDecimal travelDays;

    /**
     * 月统计区间内是否存在无法取得天数的外部出差时长。
     */
    @ApiModelProperty("出差月总计是否不完整，为 true 时显示指标不可用")
    private boolean travelIncomplete;

    /**
     * 按假期类型拆分的当月请假时长。
     */
    @ApiModelProperty("按假期类型拆分的当月请假时长")
    private List<HrAttMyLeaveStatRespVo> leaves;
}
