package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 手机端-库存余额仓库明细分页查询入参。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额仓库明细分页查询入参")
public class WmsMobileInvWarehouseReqVo extends PageVO {

    /**
     * SKU产品id
     */
    @NotNull(message = "{NotNull.WmsMobileInvWarehouseReqVo.skuPdId}")
    @ApiModelProperty(value = "SKU产品id", required = true)
    private Long skuPdId;

    /**
     * 关键词，匹配仓库名称
     */
    @ApiModelProperty(value = "关键词，匹配仓库名称")
    private String keyword;
}
