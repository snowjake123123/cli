package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 产品条码统计响应。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel(value = "PdBarcodeSummaryRespVo", description = "产品条码统计响应。")
public class PdBarcodeSummaryRespVo {

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "已维护条码数")
    private Long maintainedCount;

    @ApiModelProperty(value = "启用条码数")
    private Long enabledCount;

    @ApiModelProperty(value = "包装规格数")
    private Long packageCount;

    @ApiModelProperty(value = "停用条码数")
    private Long disabledCount;
}
