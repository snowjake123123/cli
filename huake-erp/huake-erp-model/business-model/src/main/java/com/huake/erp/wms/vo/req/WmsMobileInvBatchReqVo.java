package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 手机端-库存余额批次信息查询入参。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额批次信息查询入参")
public class WmsMobileInvBatchReqVo {

    /**
     * SKU产品id
     */
    @NotNull(message = "{NotNull.WmsMobileInvBatchReqVo.skuPdId}")
    @ApiModelProperty(value = "SKU产品id", required = true)
    private Long skuPdId;

    /**
     * 关键词，匹配系统批次号/外部批次号
     */
    @ApiModelProperty(value = "关键词，匹配系统批次号/外部批次号")
    private String keyword;
}
