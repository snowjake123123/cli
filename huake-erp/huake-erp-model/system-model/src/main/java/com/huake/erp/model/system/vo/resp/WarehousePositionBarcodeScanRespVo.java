package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 仓位条码扫码结果（移动端采购入库）：仓位所属仓库、区域、货架与仓位信息。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@Getter
@Setter
@ApiModel("WarehousePositionBarcodeScanRespVo")
public class WarehousePositionBarcodeScanRespVo {

    @ApiModelProperty("仓库 ID")
    private Long warehouseId;

    @ApiModelProperty("仓库编码")
    private String warehouseCode;

    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @ApiModelProperty("区域 ID")
    private Long warehouseAreaId;

    @ApiModelProperty("区域编码")
    private String areaCode;

    @ApiModelProperty("区域名称")
    private String areaName;

    @ApiModelProperty("货架 ID")
    private Long warehouseShelfId;

    @ApiModelProperty("货架编码")
    private String shelfCode;

    @ApiModelProperty("货架名称")
    private String shelfName;

    @ApiModelProperty("仓位 ID")
    private Long positionId;

    @ApiModelProperty("仓位编码")
    private String positionCode;

    @ApiModelProperty("仓位层级")
    private Integer layer;
}
