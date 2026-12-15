package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-02-15
 */
@Getter
@Setter
public class FmsOutputInvoiceRelationOrderProductNumResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 899129001738220630L;

    @ApiModelProperty("采购订单Id")
    private Long orderId;

    @ApiModelProperty("产品skuPdId")
    private Long skuPdId;

    @ApiModelProperty("便于组成map的key，规则orderId-skuPdId")
    private String keyStr;

    @ApiModelProperty("产品数量")
    private BigDecimal productNum;
}
