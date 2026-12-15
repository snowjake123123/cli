package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 电商订单产品SKU返回对象
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单产品SKU返回对象")
public class BizEcommerceOrderProductSkuRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("SKU行id")
    private Long id;

    @ApiModelProperty("SKU档案id")
    private Long skuPdId;

    @ApiModelProperty("SKU编码")
    private String skuPdCode;

    @ApiModelProperty("备货方式（暂固定库存）")
    private Integer stockType;

    @ApiModelProperty("SKU数量")
    private BigDecimal skuQuantity;

    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;
}
