package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 产品条码扫码校验请求（移动端采购入库）。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@Getter
@Setter
@ApiModel("PdBarcodeScanReqVo")
public class PdBarcodeScanReqVo {

    @NotBlank
    @Size(max = 64)
    @ApiModelProperty(value = "扫码得到的产品条码内容", required = true)
    private String barcode;

    @NotNull
    @ApiModelProperty(value = "当前操作的产品 SKU ID，用于校验条码归属", required = true)
    private Long skuPdId;
}
