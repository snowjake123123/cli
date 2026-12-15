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
 * 概览顶部统计返参
 *
 * @author lwk
 * @since 2025-11-27
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaDetailTopRespVo", description = "销售明细顶部统计返参")
public class SaleQuotaDetailTopRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5633095349905085707L;

    @ApiModelProperty(value = "业绩目标")
    private BigDecimal performanceQuota;

    @ApiModelProperty("业绩目标同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal performanceQuotaYear;

    @ApiModelProperty(value = "业绩目标环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal performanceQuotaChain;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("订单金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderAmountYear;

    @ApiModelProperty("订单金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderAmountChain;

    @ApiModelProperty(value = "实收总额")
    private BigDecimal receiveAmount;

    @ApiModelProperty("实收总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receiveAmountYear;

    @ApiModelProperty("实收总额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receiveAmountChain;

    @ApiModelProperty(value = "目标总人数")
    private Long totalNum;

    @ApiModelProperty(value = "目标达成人数")
    private Long achievedNum;

    @ApiModelProperty("目标达成人数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal achievedNumYear;

    @ApiModelProperty(value = "目标达成人数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal achievedNumChain;

    @ApiModelProperty(value = "平均目标完成率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal avgCompleteRate;

    @ApiModelProperty("平均目标完成率同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal avgCompleteRateYear;

    @ApiModelProperty(value = "平均目标完成率环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal avgCompleteRateChain;

    @ApiModelProperty(value = "未分配目标")
    private BigDecimal unassignedQuota;

    @ApiModelProperty("未分配目标同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unassignedQuotaYear;

    @ApiModelProperty(value = "未分配目标环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unassignedQuotaChain;
}
