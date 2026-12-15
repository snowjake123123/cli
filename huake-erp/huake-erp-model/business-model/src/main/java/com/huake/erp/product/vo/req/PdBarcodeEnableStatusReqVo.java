package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 产品条码启用状态切换请求。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
@ApiModel("PdBarcodeEnableStatusReqVo")
public class PdBarcodeEnableStatusReqVo {

    /**
     * 条码ID
     */
    @ApiModelProperty(value = "条码ID", required = true)
    @NotNull
    private Long barcodeId;
}
