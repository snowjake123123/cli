package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 调拨出库单可选仓位批次货源。
 *
 * @author sunxk
 * @since 2023-05-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "WmsTransferOutInvPosVo", description = "库存调拨出库单-仓库产品的仓位")
public class WmsTransferOutInvPosVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6075848189833352979L;

    /**
     * 产品 ID。
     */
    @ApiModelProperty("产品ID")
    private Long pdId;

    /**
     * 产品 SKU ID。
     */
    @ApiModelProperty("产品skuPdId")
    private Long skuPdId;

    /**
     * 仓位 ID，未启用仓位管理时为 0。
     */
    @ApiModelProperty("仓位ID")
    private Long positionId;

    /**
     * 仓位编码。
     */
    @ApiModelProperty("仓位编号")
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
     * 当前仓位批次的可用库存数量（最大可使用量，已扣除过期与分配、拣货等占用）。
     */
    @ApiModelProperty("可用库存")
    private BigDecimal avlCount;
}

