package com.huake.erp.hr.vo.resp.scheme;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

/**
 * 绩效方案评估日期计算结果。
 *
 * @author heyangyang
 * @since 2026-12-01
 */
@Getter
@AllArgsConstructor
@ApiModel("绩效方案评估日期计算结果")
public class PerfSchemeEvaluateTimeRespVo {

    @ApiModelProperty("评估日期，格式 yyyy-MM-dd")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private final LocalDate evaluateTime;

    @ApiModelProperty("采用的评估日设置，取值 1 至 31")
    private final Integer evaluationPeriod;
}
