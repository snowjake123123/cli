package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 库存对账统计响应vo
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Data
@ApiModel(value = "FmsInvReconciliationStatisticsRespVo", description = "库存对账统计")
public class FmsInvReconciliationStatisticsRespVo {

    @ApiModelProperty("期初库存总量")
    private BigDecimal openingBalanceTotal = BigDecimal.ZERO;

    @ApiModelProperty("期初库存总金额")
    private BigDecimal openingBalanceTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty("本期入库总量")
    private BigDecimal entryTotal = BigDecimal.ZERO;

    @ApiModelProperty("本期出库总量")
    private BigDecimal outboundTotal = BigDecimal.ZERO;

    @ApiModelProperty("期末库存总量")
    private BigDecimal closingBalanceTotal = BigDecimal.ZERO;

}
