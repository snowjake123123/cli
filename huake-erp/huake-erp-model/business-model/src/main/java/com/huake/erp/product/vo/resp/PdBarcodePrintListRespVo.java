package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 产品条码打印列表行。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodePrintListRespVo")
public class PdBarcodePrintListRespVo {

    @ApiModelProperty(value = "条码ID")
    private Long barcodeId;

    @ApiModelProperty(value = "条码编号（保留前导零）")
    private String barcode;

    @ApiModelProperty(value = "码制：1 EAN-13，2 ITF-14，3 CODE128")
    private Integer symbology;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "产品中文名")
    private String productName;
}
