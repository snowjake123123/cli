package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 调拨入库落位查询响应：一个来源批次的当前在途和目的仓落位草稿
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInPlacementDetailRespVo", description = "调拨入库落位查询响应")
public class WmsTransferInPlacementDetailRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("调拨入库单 ID")
    private Long inOrderId;

    @ApiModelProperty("ERP 调拨出库产品行 ID")
    private Long sourceTransferProductId;

    @ApiModelProperty("ERP 调拨出库实际货源明细 ID")
    private Long sourceTransferDetailId;

    @ApiModelProperty("调拨出库货源稳定键")
    private String sourceLineKey;

    @ApiModelProperty("产品 ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String productCode;

    @ApiModelProperty("产品名称")
    private String productName;

    @ApiModelProperty("SKU ID")
    private Long skuPdId;

    @ApiModelProperty("SKU 编码")
    private String skuCode;

    @ApiModelProperty("规格")
    private String specification;

    @ApiModelProperty("目的仓库 ID")
    private Long destinationWarehouseId;

    @ApiModelProperty("目的仓库名称")
    private String destinationWarehouseName;

    @ApiModelProperty("原实际出库系统批次号")
    private String systemBatchNo;

    @ApiModelProperty("原实际出库外部批次号")
    private String externalBatchNo;

    @ApiModelProperty("原系统批次来源值")
    private Integer systemBatchType;

    @ApiModelProperty("原系统批次来源国际化名称")
    private String batchSource;

    @ApiModelProperty("原外部批次生产日期")
    private LocalDate productionDate;

    @ApiModelProperty("原外部批次失效日期")
    private LocalDate expiryDate;

    @ApiModelProperty("剩余有效天数")
    private Integer remainingDays;

    @ApiModelProperty("效期状态：1 正常、2 已过期、3 未知")
    private Integer expiryStatus;

    @ApiModelProperty("效期状态国际化名称")
    private String expiryStatusName;

    @ApiModelProperty("当前仍待调入数量")
    private BigDecimal remainingQty;

    @ApiModelProperty("ERP 当前已保存目的仓落位草稿数量合计")
    private BigDecimal savedPlacementQty;

    @ApiModelProperty("max(remainingQty-savedPlacementQty,0)")
    private BigDecimal pendingPlacementQty;

    @ApiModelProperty("savedPlacementQty=remainingQty 且来源、仓位仍有效时为 true")
    private Boolean placementCompleteFlag;

    @ApiModelProperty("当前来源批次的目的仓落位草稿明细")
    private List<WmsTransferInPlacementItemRespVo> placementItems;

}
