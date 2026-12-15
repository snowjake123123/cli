package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-08-29
 */

@Getter
@Setter
public class FmsInputInvoiceRelOrderProductAndCostReqVo implements Serializable {

    @ApiModelProperty("关联订单id")
    private Long relOrderId;

    @ApiModelProperty("关联订单类型")
    private Integer relOrderType;

    @ApiModelProperty("组织id")
    private Long orgId;

}
