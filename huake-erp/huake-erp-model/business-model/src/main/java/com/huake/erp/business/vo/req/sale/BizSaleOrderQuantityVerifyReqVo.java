package com.huake.erp.business.vo.req.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售订单数量校验请求类
 *
 * @author heyangyang
 * @since 2026-03-24
 */

@Getter
@Setter
@ApiModel(value = "BizSaleOrderQuantityVerifyReqVo", description = "销售变更单产品变更请求参数")
public class BizSaleOrderQuantityVerifyReqVo implements Serializable {

    @ApiModelProperty("销售订单ID")
    @NotNull(message = "{NotNull.BizSaleOrderQuantityVerifyReqVo.saleId}")
    private Long saleId;

    @ApiModelProperty("销售订单产品id")
    @NotNull(message = "{NotNull.BizSaleOrderQuantityVerifyReqVo.pdId}")
    private Long pdId;

    @ApiModelProperty("销售订单标品数量")
    private BigDecimal normalQuantity;

    @ApiModelProperty("销售订单赠品数量")
    private BigDecimal giveawayQuantity;
}
