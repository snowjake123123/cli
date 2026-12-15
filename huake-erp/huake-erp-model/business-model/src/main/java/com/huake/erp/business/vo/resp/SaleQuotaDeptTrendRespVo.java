package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 部门级目标统计返参
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaDeptTrendRespVo", description = "部门级目标统计返参")
public class SaleQuotaDeptTrendRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -816160180552005555L;

    @ApiModelProperty(value = "月份")
    private Integer month;

    @ApiModelProperty(value = "业绩目标")
    private BigDecimal performanceQuota = BigDecimal.ZERO;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal saleTotal = BigDecimal.ZERO;

    @ApiModelProperty(value = "实收金额")
    private BigDecimal receiveTotal = BigDecimal.ZERO;

    @ApiModelProperty(value = "目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal performanceCompleteRate = BigDecimal.ZERO;
}
