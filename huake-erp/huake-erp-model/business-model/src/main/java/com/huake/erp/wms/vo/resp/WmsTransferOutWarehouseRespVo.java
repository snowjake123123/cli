package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 调拨出库单产品仓库仓位批次弹窗响应。
 *
 * @author 杨海生
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel(value = "WmsTransferOutWarehouseRespVo", description = "调拨出库单产品仓库仓位批次弹窗响应")
public class WmsTransferOutWarehouseRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前调拨产品名称。
     */
    @ApiModelProperty("产品名称")
    private String productName;

    /**
     * 当前产品计划调拨数量。
     */
    @ApiModelProperty("计划调拨数")
    private BigDecimal plannedTransferQty;

    /**
     * 当前产品已实际调拨出库数量。
     */
    @ApiModelProperty("已调拨出库数")
    private BigDecimal transferredOutQty;

    /**
     * 当前产品剩余可调拨计划数量。
     */
    @ApiModelProperty("计划调拨剩余量")
    private BigDecimal remainingTransferQty;

    /**
     * 来源仓库是否启用仓位管理。
     */
    @ApiModelProperty("是否启用仓位管理")
    private Boolean positionManagementEnabled;

    /**
     * 当前可调拨库存批次候选。
     */
    @ApiModelProperty("当前可调拨库存批次候选")
    private List<WmsTransferOutInvPosVo> candidateDetails;

    /**
     * 当前产品已保存的精确仓位批次明细。
     */
    @ApiModelProperty("当前已保存精确批次明细")
    private List<WmsTransferOutWarehouseDetailRespVo> savedDetails;
}
