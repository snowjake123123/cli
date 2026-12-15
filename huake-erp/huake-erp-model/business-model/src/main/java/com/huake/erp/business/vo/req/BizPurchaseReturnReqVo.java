package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 采购订单分析报表统计采购退货vo
 *
 * @author lwk
 * @date 2024/10/15
 */
@Data
@ApiModel(value = "BizPurchaseReturnReqVo", description = "采购订单分析报表统计采购退货vo")
public class BizPurchaseReturnReqVo {

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品数量")
    private BigDecimal purchaseNum;
}
