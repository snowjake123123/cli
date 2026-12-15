package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 仓库/仓位位置条码打印列表行。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("WarehousePositionBarcodePrintListRespVo")
public class WarehousePositionBarcodePrintListRespVo {

    @ApiModelProperty(value = "条码ID")
    private Long barcodeId;

    @ApiModelProperty(value = "位置条码(CODE128)")
    private String barcode;

    @ApiModelProperty(value = "条码对象类型：1 仓库 2 仓位")
    private Integer objectType;

    @ApiModelProperty(value = "仓库 ID 或仓位 ID")
    private Long objectId;

    @ApiModelProperty(value = "仓库名称（仓位行返回所属仓库名称，国际化）")
    private String warehouseName;

    @ApiModelProperty(value = "仓位编码（仅仓位行非空）")
    private String positionCode;
}
