package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * bom产品信息
 *
 * @author heyangyang
 * @since 2025-07-01
 */

@Getter
@Setter
public class PdBomProductInfoRespVo implements Serializable {

    @ApiModelProperty(value = "spu id")
    private Long pdId;

    @ApiModelProperty(value = "skuId")
    private Long skuPdId;

    @ApiModelProperty(value = "spu编码")
    private String pdCode;

    @ApiModelProperty(value = "sku编码")
    private String skuPdCode;

    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "产品规格")
    private String specsCnName;


}
