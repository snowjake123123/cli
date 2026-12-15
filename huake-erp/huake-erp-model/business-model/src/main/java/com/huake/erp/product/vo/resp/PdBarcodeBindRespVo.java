package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 手机现场绑定厂家条码响应。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel(value = "PdBarcodeBindRespVo", description = "手机现场绑定厂家条码响应。")
public class PdBarcodeBindRespVo {

    @ApiModelProperty(value = "条码ID")
    private Long barcodeId;

    @ApiModelProperty(value = "条码编号")
    private String barcode;

    @ApiModelProperty(value = "条码码制：1 EAN-13，2 ITF-14，3 CODE128")
    private Integer symbology;

    @ApiModelProperty(value = "换算率：包装规格对应的基本单位数量")
    private BigDecimal conversionRate;

    @ApiModelProperty(value = "基础计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "是否主码")
    private Boolean primaryFlag;
}
