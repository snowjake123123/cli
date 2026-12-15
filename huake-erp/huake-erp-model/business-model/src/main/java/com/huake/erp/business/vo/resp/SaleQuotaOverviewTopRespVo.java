package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 概览顶部统计返参
 *
 * @author lwk
 * @since 2025-11-27
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaOverviewTopRespVo", description = "概览顶部统计返参")
public class SaleQuotaOverviewTopRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -816160180552005555L;

    @ApiModelProperty(value = "年度业绩目标")
    private BigDecimal performanceQuota;

    @ApiModelProperty("年度业绩目标同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal performanceQuotaYear;

    @ApiModelProperty(value = "已完成年度业绩目标")
    private BigDecimal completedPerformanceQuota;

    @ApiModelProperty(value = "年度业绩目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal performanceCompleteRate;

    @ApiModelProperty(value = "部门平均业绩目标")
    private BigDecimal deptAvgPerformanceQuota;
    
    @ApiModelProperty("部门平均业绩目标同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal deptAvgPerformanceQuotaYear;

    @ApiModelProperty(value = "部门平均业绩目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal deptAvgPerformanceQuotaRate;

    @ApiModelProperty(value = "员工平均业绩目标")
    private BigDecimal empAvgPerformanceQuota;

    @ApiModelProperty("员工平均业绩目标同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal empAvgPerformanceQuotaYear;

    @ApiModelProperty(value = "员工平均业绩目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal empAvgPerformanceQuotaRate;

    @ApiModelProperty(value = "年度实收总额")
    private BigDecimal receiveTotal;

    @ApiModelProperty("年度实收总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receiveTotalYear;

    @ApiModelProperty(value = "年度实收总额目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receiveTotalYearRate;

    @ApiModelProperty(value = "年度挑战目标")
    private BigDecimal challengeQuota;

    @ApiModelProperty("挑战较年度业绩")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal challengeQuotaYear;

    @ApiModelProperty(value = "年度挑战目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal challengeCompleteRate;

    @ApiModelProperty(value = "年度未分配目标")
    private BigDecimal unassignedQuota;

    @Data
    public static class DeptAvgQuotaCal {
        private Long deptId;
        private BigDecimal performanceQuota;
        private BigDecimal receiveTotal;
    }
}
