package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 售后服务单-选择产品-查询条件
 *
 * @author jiangzc
 * @since 2026-06-04
 */
@Data
@ToString(callSuper = true)
@ApiModel(value = "BizAfterSalesSelectSkuProductReq", description = "售后服务单-选择产品sku")
public class BizAfterSalesSelectSkuProductReq {

    @ApiModelProperty(value = "销售订单ID")
    @NotNull(message = "{NotNull.BizAfterSales.saleId}")
    private Long saleId;

    @ApiModelProperty(value = "销售订单类型")
    @NotNull(message = "{NotNull.BizAfterSales.saleType}")
    private Integer saleType;

    @ApiModelProperty(value = "产品Id")
    @NotNull(message = "{NotNull.BizAfterSales.pdId}")
    private Long pdId;

}
