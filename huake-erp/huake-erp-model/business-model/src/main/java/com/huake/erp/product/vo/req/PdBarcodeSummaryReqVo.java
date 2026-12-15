package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 产品条码统计请求。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PdBarcodeSummaryReqVo")
public class PdBarcodeSummaryReqVo {

    @NotNull
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;
}
