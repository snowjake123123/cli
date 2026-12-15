package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 目标统计返参
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Data
@ApiModel(value = "SaleQuotaCompanyStatisticsRespVo", description = "目标统计返参")
public class SaleQuotaStatisticsBaseRespVo implements Serializable {
    private static final long serialVersionUID = -1L;
    
    @ApiModelProperty(value = "年度")
    private Integer year;
    
    @ApiModelProperty(value = "挑战目标")
    private BigDecimal challengeQuota = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "业绩目标")
    private BigDecimal performanceQuota = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "实收金额")
    private BigDecimal receiveTotal = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "业绩完成率")
    @BigDecimalCustomize(scale = 4)
    private BigDecimal performanceCompleteRate;
    private Long id;
}
