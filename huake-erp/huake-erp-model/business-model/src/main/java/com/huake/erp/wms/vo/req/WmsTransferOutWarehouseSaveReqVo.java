package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 调拨出库单产品仓库仓位批次保存入参。
 *
 * @author 杨海生
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel(value = "WmsTransferOutWarehouseSaveReqVo", description = "调拨出库单产品仓库仓位批次保存入参")
public class WmsTransferOutWarehouseSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 调拨出库单 ID。
     */
    @NotNull(message = "{NotNull.WmsTransferOutWarehouse.orderId}")
    @ApiModelProperty(value = "调拨出库单 ID", required = true)
    private Long orderId;

    /**
     * 调拨出库单产品行 ID。
     */
    @NotNull(message = "{NotNull.WmsTransferOutWarehouse.productId}")
    @ApiModelProperty(value = "调拨出库单产品行 ID", required = true)
    private Long productId;

    /**
     * 仓库仓位批次保存明细。
     */
    @Valid
    @ApiModelProperty("仓库仓位批次保存明细")
    private List<WmsTransferOutWarehouseSaveItemReqVo> details;
}
