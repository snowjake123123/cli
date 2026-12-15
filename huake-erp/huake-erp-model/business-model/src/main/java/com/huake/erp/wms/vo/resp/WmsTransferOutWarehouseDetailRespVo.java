package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 调拨出库单已保存仓库仓位批次明细响应。
 *
 * @author 杨海生
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel(value = "WmsTransferOutWarehouseDetailRespVo", description = "调拨出库单已保存仓库仓位批次明细响应")
public class WmsTransferOutWarehouseDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓位 ID，未启用仓位管理时为 0。
     */
    @ApiModelProperty("仓位 ID")
    private Long positionId;

    /**
     * 仓位编码。
     */
    @ApiModelProperty("仓位编码")
    private String positionCode;

    /**
     * 仓位名称。
     */
    @ApiModelProperty("仓位名称")
    private String positionName;

    /**
     * 系统批次号。
     */
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;

    /**
     * 系统批次类型。
     */
    @ApiModelProperty("系统批次类型")
    private Integer systemBatchType;

    /**
     * 外部批次号。
     */
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    /**
     * 批次生产日期。
     */
    @ApiModelProperty("生产日期")
    private LocalDate productionDate;

    /**
     * 批次失效日期。
     */
    @ApiModelProperty("失效日期")
    private LocalDate expiryDate;

    /**
     * 距离失效日期的剩余天数。
     */
    @ApiModelProperty("剩余有效天数")
    private Integer remainingDays;

    /**
     * 当前效期状态。
     */
    @ApiModelProperty("效期状态")
    private Integer expiryStatus;

    /**
     * 当前批次可调拨数量。
     */
    @ApiModelProperty("可用数量")
    private BigDecimal availableQty;

    /**
     * 当前保存的调拨出库数量。
     */
    @ApiModelProperty("调拨出库数")
    private BigDecimal transferCount;
}
