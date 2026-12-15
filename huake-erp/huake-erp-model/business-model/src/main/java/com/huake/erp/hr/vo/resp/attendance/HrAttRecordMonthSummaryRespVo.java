package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤详情自然月指标。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤详情自然月指标")
public class HrAttRecordMonthSummaryRespVo {

    /**
     * 出勤分钟大于零的人员日数，存在外部来源时为空。
     */
    @ApiModelProperty("出勤分钟大于零的人员日数，存在外部来源时为空")
    private Integer attendanceDays;

    /**
     * 沿用现有统计口径的应出勤日数。
     */
    @ApiModelProperty("沿用现有统计口径的应出勤日数")
    private Integer dueDays;

    /**
     * 平均工时小时数，分母为零或存在外部来源时为空。
     */
    @ApiModelProperty("平均工时小时数，分母为零或存在外部来源时为空")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal averageAttendanceHours;

    /**
     * 迟到、严重迟到及旷工迟到合计次数。
     */
    @ApiModelProperty("迟到、严重迟到及旷工迟到合计次数")
    private Integer lateCount;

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
}
