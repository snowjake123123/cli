package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author lwk
 * @since 2025-05-18
 */
@Getter
@Setter
public class BizSaleOrderProductSelectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3236256677264654863L;

    @ApiModelProperty(name = "订单id")
    private Long orderId;

    @ApiModelProperty(name = "订单类型")
    private Integer orderType;
    /**
     * 产品id
     */
    @ApiModelProperty(name = "产品id")
    private Long pdId;

    @ApiModelProperty(name = "skuPdId")
    private Long skuPdId;
}
