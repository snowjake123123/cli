package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 供应退货实际分配批次及来源入库单数据。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@ApiModel(value = "BizSupplyReturnAllocatedBatchVo", description = "供应退货实际分配批次及来源入库单数据")
public class BizSupplyReturnAllocatedBatchVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 供应退货产品行 ID。
     */
    @ApiModelProperty(value = "供应退货产品行ID")
    private Long productId;

    /**
     * 产品 ID。
     */
    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    /**
     * SKU 产品 ID。
     */
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    /**
     * 仓库类型：1 标品、2 赠品、3 次品。
     */
    @ApiModelProperty(value = "仓库类型：1标品、2赠品、3次品")
    private Integer warehouseType;

    /**
     * 实际分配仓库 ID。
     */
    @ApiModelProperty(value = "实际分配仓库ID")
    private Long warehouseId;

    /**
     * 实际分配仓库名称。
     */
    @ApiModelProperty(value = "实际分配仓库名称")
    private String warehouseName;

    /**
     * 实际分配仓位 ID，未启用仓位时为 0。
     */
    @ApiModelProperty(value = "实际分配仓位ID，未启用仓位时为0")
    private Long positionId;

    /**
     * 实际分配仓位编码。
     */
    @ApiModelProperty(value = "实际分配仓位编码")
    private String positionCode;

    /**
     * 实际分配仓位名称。
     */
    @ApiModelProperty(value = "实际分配仓位名称")
    private String positionName;

    /**
     * 系统批次号。
     */
    @ApiModelProperty(value = "系统批次号")
    private String systemBatchNo;

    /**
     * 系统批次来源类型。
     */
    @ApiModelProperty(value = "系统批次来源类型")
    private Integer systemBatchType;

    /**
     * 外部批次号。
     */
    @ApiModelProperty(value = "外部批次号")
    private String externalBatchNo;

    /**
     * 生产日期。
     */
    @ApiModelProperty(value = "生产日期")
    private LocalDate productionDate;

    /**
     * 失效日期，首个不可用日。
     */
    @ApiModelProperty(value = "失效日期，首个不可用日")
    private LocalDate expiryDate;

    /**
     * 当前有效分配数量。
     */
    @ApiModelProperty(value = "当前有效分配数量")
    private BigDecimal effectiveAllocationQty;

    /**
     * 已完成出库数量。WMS 完成出库后事实行有效分配清零、仅保留出库量，需与有效分配分别下发。
     */
    @ApiModelProperty(value = "已完成出库数量")
    private BigDecimal outboundQty;

    /**
     * 来源入库单据类型。
     */
    @ApiModelProperty(value = "来源入库单据类型")
    private Integer inboundBillType;

    /**
     * 来源入库单据 ID。
     */
    @ApiModelProperty(value = "来源入库单据ID")
    private Long inboundBillId;

    /**
     * 来源入库单据编号。
     */
    @ApiModelProperty(value = "来源入库单据编号")
    private String inboundBillCode;

    /**
     * 来源入库单据制单人 ID。
     */
    @ApiModelProperty(value = "来源入库单据制单人ID")
    private Long inboundBillCreatorId;

    /**
     * 来源入库单据产品行 ID。
     */
    @ApiModelProperty(value = "来源入库单据产品行ID")
    private Long inboundBillProductId;
}
