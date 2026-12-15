package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdBomProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * BOM产品详情页返回数据
 *
 * @author heyangyang
 * @since 2025-07-03
 */

@Getter
@Setter
public class PdBomProductDetailRespVo extends PdBomProduct implements Serializable {

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "SKU产品编码")
    private String skuPdCode;

    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品规格")
    private String specsCnName;

    @ApiModelProperty(value = "单位")
    private String meterUnitName;

    @ApiModelProperty(value = "供货商")
    private String supplierName;

}
