package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品SKU与产品编码 展示对象
 *
 * @since 2026-11-30
 */
@Getter
@Setter
@ApiModel(value = "PdSkuPdCodeVo", description = "产品SKU与产品编码")
public class PdSkuPdCodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("sku_pd_id")
    private Long skuPdId;

    @ApiModelProperty("产品编码")
    private String pdCode;
}
