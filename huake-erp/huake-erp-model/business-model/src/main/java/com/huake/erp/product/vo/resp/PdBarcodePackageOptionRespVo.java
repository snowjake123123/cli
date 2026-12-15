package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 产品条码包装规格候选响应。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodePackageOptionRespVo")
public class PdBarcodePackageOptionRespVo {

    @ApiModelProperty(value = "包装规格ID")
    private Long packageId;

    @ApiModelProperty(value = "包装规格名称")
    private String packageModes;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    @ApiModelProperty(value = "换算率（内装基础单位数量）")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "基础计量单位名称")
    private String meterUnitName;
}
