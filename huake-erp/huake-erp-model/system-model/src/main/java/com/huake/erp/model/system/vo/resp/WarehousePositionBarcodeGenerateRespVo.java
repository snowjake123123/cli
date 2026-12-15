package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 仓库/仓位位置条码历史补齐响应。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("WarehousePositionBarcodeGenerateRespVo")
public class WarehousePositionBarcodeGenerateRespVo {

    /**
     * 本次新建的仓库条码数
     */
    @ApiModelProperty(value = "本次新建的仓库条码数")
    private Integer warehouseGeneratedCount;

    /**
     * 已有条码记录跳过的仓库数
     */
    @ApiModelProperty(value = "已有条码记录跳过的仓库数")
    private Integer warehouseSkippedCount;

    /**
     * 本次新建的仓位条码数
     */
    @ApiModelProperty(value = "本次新建的仓位条码数")
    private Integer positionGeneratedCount;

    /**
     * 已有条码记录跳过的仓位数
     */
    @ApiModelProperty(value = "已有条码记录跳过的仓位数")
    private Integer positionSkippedCount;
}
