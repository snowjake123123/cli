package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 采购订单供货商付款Vo
 *
 * @author lwk
 * @date 2024/09/13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单供货商付款Vo")
public class BizPurchaseSupplierPaymentVo implements Serializable {

    @ApiModelProperty("供货商id")
    @NotNull(message = "{NotNull.BizPurchaseSupplierPaymentVo.supplierId}")
    private Long supplierId;

    @ApiModelProperty("付款条件")
    @NotNull(message = "{NotNull.BizPurchaseSupplierPaymentVo.paymentClause}")
    private Integer paymentClause;
}
