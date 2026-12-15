package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 产品条码包装规格候选请求。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodePackageOptionReqVo")
public class PdBarcodePackageOptionReqVo {

    @NotNull
    @ApiModelProperty(value = "SKU ID", required = true)
    private Long skuPdId;
}
