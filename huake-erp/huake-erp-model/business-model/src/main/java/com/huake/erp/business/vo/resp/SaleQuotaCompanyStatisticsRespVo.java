package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 公司级目标统计返参
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Data
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaCompanyStatisticsRespVo", description = "公司级目标统计返参")
public class SaleQuotaCompanyStatisticsRespVo extends SaleQuotaStatisticsBaseRespVo implements Serializable {
    private static final long serialVersionUID = -1L;
    
    @ApiModelProperty(value = "Q1业绩目标")
    private BigDecimal q1PerformanceQuota = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q1实收金额")
    private BigDecimal q1ReceiveTotal = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q2业绩目标")
    private BigDecimal q2PerformanceQuota = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q2实收金额")
    private BigDecimal q2ReceiveTotal = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q3业绩目标")
    private BigDecimal q3PerformanceQuota = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q3实收金额")
    private BigDecimal q3ReceiveTotal = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q4业绩目标")
    private BigDecimal q4PerformanceQuota = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "Q4实收金额")
    private BigDecimal q4ReceiveTotal = BigDecimal.ZERO;
}
