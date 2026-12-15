package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2025-05-30
 */
@Setter
@Getter
public class FmsOutputInvoiceRelationOrderProductResp extends FmsOutputInvoiceRelationOrderProduct {

    @ApiModelProperty(value = "销售订单id")
    private Long saleOrderId;
}
