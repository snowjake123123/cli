package com.huake.erp.fms.vo.redflush;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 付款单子单信息
 *
 * @author kimi
 * @since 2026-06-03
 **/
@Data
@ApiModel(value = "FmsPaymentSubOrderVO", description = "付款单子单信息")
public class FmsPaymentSubOrderVO {
    @ApiModelProperty(value = "付款单子单ID")
    private Long billId;

    @ApiModelProperty(value = "付款单子单号")
    private String billCode;

    @ApiModelProperty(value = "是否还可以红冲，false:置灰不可勾选")
    private Boolean canRedReverse;
}
