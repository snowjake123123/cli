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
@ApiModel(value = "BizSaleOrderQuantityDelVerifyProductReqVo", description = "销售变更单产品删除产品请求参数")
public class BizSaleOrderQuantityDelVerifyProductReqVo implements Serializable {

    @ApiModelProperty("销售订单产品id")
    @NotNull(message = "{NotNull.BizSaleOrderQuantityVerifyReqVo.pdId}")
    private Long pdId;

    @ApiModelProperty("销售订单产品数量")
    @NotNull(message = "{NotNull.BizSaleOrderQuantityVerifyReqVo.quantity}")
    private BigDecimal quantity;

}
