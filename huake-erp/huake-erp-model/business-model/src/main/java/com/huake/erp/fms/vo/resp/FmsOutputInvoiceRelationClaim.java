package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 关联订单-收款认领单反参
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Setter
@Getter
@ToString
@ApiModel("关联订单-收款认领单反参")
public class FmsOutputInvoiceRelationClaim {

    @ApiModelProperty("收款认领单id")
    private Long claimId;

    @ApiModelProperty("收款认领单编号")
    private String claimCode;

    @ApiModelProperty("收款认领单实收金额")
    private BigDecimal realIncomeAmount;

    @ApiModelProperty("收款认领单付款名称")
    private String paymentName;
}
