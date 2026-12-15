package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 获取指导价信息
 *
 * @author heyangyang
 * @since 2024-03-22
 */

@Getter
@Setter
@ApiModel("获取指导价信息")
public class PdGuidePriceReqVo implements Serializable {

    /**
     * 产品id
     */
    @NotNull(message = "{NotNull.PdGuidePriceReqVo.pdId}")
    private Long pdId;

    /**
     * 产品数量
     */
    @NotNull(message = "{NotNull.PdGuidePriceReqVo.quantity}")
    private BigDecimal quantity;

    /**
     * 币别id
     */
    private String getCurrencyName;

    @ApiModelProperty("产品SKUID")
    private Long skuPdId;

}
