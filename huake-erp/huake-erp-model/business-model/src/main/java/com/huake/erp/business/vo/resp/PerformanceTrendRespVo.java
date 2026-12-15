package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PerformanceTrendRespVo", description = "目标趋势查询结果")
public class PerformanceTrendRespVo {

    @ApiModelProperty(value = "月份（1-12）")
    private Integer month;

    @ApiModelProperty(value = "业绩金额（万）")
    private BigDecimal performanceAmount;
}
