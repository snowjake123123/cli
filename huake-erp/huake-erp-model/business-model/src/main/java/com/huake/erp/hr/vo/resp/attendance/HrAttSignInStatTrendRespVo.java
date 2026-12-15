package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 签到趋势周期指标，仅返回有签到的周期。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
public class HrAttSignInStatTrendRespVo {
    @ApiModelProperty("自然周期首日，作为周期键，UTC+8")
    private LocalDate periodStart;
    @ApiModelProperty("周期内实际查询起日（含）")
    private LocalDate startDate;
    @ApiModelProperty("周期内实际查询止日（含）")
    private LocalDate endDate;
    @ApiModelProperty("签到次数，含三种状态")
    private Long signInCount;
    @ApiModelProperty("最终异常记录数")
    private Long abnormalCount;
}
