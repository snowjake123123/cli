package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2026-08-18
 */

@Getter
@Setter
public class FmsOutputInvoiceStubWriteOffConfirmVo {

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("关联订单id")
    private Long outputInvoiceId;

    @ApiModelProperty("关联销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("核销金额")
    private Double confirmAmount;
}
