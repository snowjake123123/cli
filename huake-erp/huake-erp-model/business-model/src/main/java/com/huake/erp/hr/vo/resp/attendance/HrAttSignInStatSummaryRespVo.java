package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

/**
 * 签到统计五指标及只读范围，时长同时输出分钟数和国际化展示文案。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
public class HrAttSignInStatSummaryRespVo {
    @ApiModelProperty("实际开始日期（含），UTC+8")
    private LocalDate startDate;
    @ApiModelProperty("实际结束日期（含），UTC+8")
    private LocalDate endDate;
    @ApiModelProperty("只读范围：1仅本人 2本人及授权团队")
    private Integer scope;
    @ApiModelProperty("可用排行维度：1人员 2对象 3部门")
    private List<Integer> availableRankTypes;
    @ApiModelProperty("签到次数，含签到中、正常、异常")
    private Long signInCount;
    @ApiModelProperty("去重签到人数，按用户ID")
    private Long personCount;
    @ApiModelProperty("非空对象数，按类型和对象ID去重")
    private Long objectCount;
    @ApiModelProperty("最终异常记录数，多原因只计一次")
    private Long abnormalCount;
    @ApiModelProperty("正常且有效签退记录总分钟数")
    private Long normalDurationMinutes;
    @ApiModelProperty("正常且有效签退的记录数，包含合法0分钟")
    private Long normalDurationCount;
    @ApiModelProperty("平均停留分钟数，向下取整；无合格记录为null")
    private Long averageDurationMinutes;
    @ApiModelProperty("平均拜访时长文案，省略零值单位，例如12 分钟、1 小时、1 小时 12 分；零或无合格记录显示—")
    private String averageDurationText;
}
