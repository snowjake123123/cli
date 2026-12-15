package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 仓库/仓位位置条码扫码请求（移动端采购入库）。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@Getter
@Setter
@ApiModel("WarehousePositionBarcodeScanReqVo")
public class WarehousePositionBarcodeScanReqVo {

    @NotBlank
    @Size(max = 64)
    @ApiModelProperty(value = "扫码得到的位置条码内容", required = true)
    private String barcode;

    @NotNull
    @ApiModelProperty(value = "当前入库单仓库 ID，用于校验仓位归属", required = true)
    private Long warehouseId;
}
