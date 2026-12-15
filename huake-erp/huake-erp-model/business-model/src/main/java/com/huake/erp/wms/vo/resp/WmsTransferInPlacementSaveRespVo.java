package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 调拨入库落位保存响应
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInPlacementSaveRespVo", description = "调拨入库落位保存响应")
public class WmsTransferInPlacementSaveRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("调拨入库单 ID")
    private Long inOrderId;

    @ApiModelProperty("ERP 调拨出库实际货源明细 ID")
    private Long sourceTransferDetailId;

    @ApiModelProperty("调拨出库货源稳定键")
    private String sourceLineKey;

    @ApiModelProperty("保存校验时的 WMS 当前在途剩余量；后续提交仍须重新查询")
    private BigDecimal remainingQty;

    @ApiModelProperty("ERP 当前已保存目的仓落位草稿数量合计")
    private BigDecimal savedPlacementQty;

    @ApiModelProperty("max(remainingQty-savedPlacementQty,0)")
    private BigDecimal pendingPlacementQty;

    @ApiModelProperty("savedPlacementQty=remainingQty 且来源、仓位仍有效时为 true")
    private Boolean placementCompleteFlag;

    @ApiModelProperty("保存后的目的仓落位草稿明细")
    private List<WmsTransferInPlacementItemRespVo> placementItems;

}
