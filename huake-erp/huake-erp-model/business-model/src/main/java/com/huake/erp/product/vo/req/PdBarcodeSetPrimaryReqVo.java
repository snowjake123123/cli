package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 产品主条码切换请求，再次操作当前主条码时取消主条码设置。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodeSetPrimaryReqVo")
public class PdBarcodeSetPrimaryReqVo {

    /**
     * 待切换主条码状态的条码ID
     */
    @ApiModelProperty(value = "待切换主条码状态的条码ID", required = true)
    @NotNull
    private Long barcodeId;
}
