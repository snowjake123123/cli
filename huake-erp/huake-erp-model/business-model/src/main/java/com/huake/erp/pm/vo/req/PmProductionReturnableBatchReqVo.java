package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 退料入库可选来源批次查询请求。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("PmProductionReturnableBatchReqVo")
public class PmProductionReturnableBatchReqVo {

    /**
     * 来源单据类型：生产订单或委外订单
     */
    @NotNull(message = "{NotNull.PmProductionReturnableBatchReqVo.sourceBillType}")
    @ApiModelProperty("来源单据类型：生产订单或委外订单")
    private Integer sourceBillType;

    /**
     * 来源单据ID
     */
    @NotNull(message = "{NotNull.PmProductionReturnableBatchReqVo.sourceBillId}")
    @ApiModelProperty("来源单据ID")
    private Long sourceBillId;

    /**
     * 来源生产或委外物料行ID
     */
    @NotNull(message = "{NotNull.PmProductionReturnableBatchReqVo.sourceMaterialLineId}")
    @ApiModelProperty("来源生产或委外物料行ID")
    private Long sourceMaterialLineId;

    /**
     * 产品ID
     */
    @NotNull(message = "{NotNull.PmProductionReturnableBatchReqVo.pdId}")
    @ApiModelProperty("产品ID")
    private Long pdId;

    /**
     * SKU产品ID
     */
    @NotNull(message = "{NotNull.PmProductionReturnableBatchReqVo.skuPdId}")
    @ApiModelProperty("SKU产品ID")
    private Long skuPdId;

    /**
     * 退料入库单ID；草稿编辑时用于排除当前单据
     */
    @ApiModelProperty("退料入库单ID；草稿编辑时用于排除当前单据")
    private Long entryId;

    /**
     * 系统批次号或外部批次号关键字
     */
    @ApiModelProperty("系统批次号或外部批次号关键字")
    private String batchKeyword;
}
