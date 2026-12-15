package com.huake.erp.business.vo.req.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 销售订单数量校验请求类
 *
 * @author heyangyang
 * @since 2026-03-24
 */

@Getter
@Setter
@ApiModel(value = "BizSaleOrderQuantityDelVerifyReqVo", description = "销售变更单产品删除请求参数")
public class BizSaleOrderQuantityDelVerifyReqVo implements Serializable {

    @ApiModelProperty("销售订单ID")
    @NotNull(message = "{NotNull.BizSaleOrderQuantityVerifyReqVo.saleId}")
    private Long saleId;

    @ApiModelProperty("销售订单产品id")
    @NotNull(message = "{NotNull.BizSaleOrderQuantityVerifyReqVo.pdId}")
    private List<BizSaleOrderQuantityDelVerifyProductReqVo> pdList;

}
