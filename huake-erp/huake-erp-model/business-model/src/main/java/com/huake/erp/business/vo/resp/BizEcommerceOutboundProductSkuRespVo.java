package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 电商出库单产品SKU返回对象
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单产品SKU返回对象")
public class BizEcommerceOutboundProductSkuRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("SKU行id")
    private Long id;

    @ApiModelProperty("SKU档案id")
    private Long skuPdId;

    @ApiModelProperty("SKU编码")
    private String skuPdCode;

    @ApiModelProperty("备货方式")
    private Integer stockType;

    @BigDecimalCustomize(scale = 2)
    @ApiModelProperty("SKU数量")
    private BigDecimal skuQuantity;

    @ApiModelProperty("供货商名称")
    private String supplierName;
}
