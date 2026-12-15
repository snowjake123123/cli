package com.huake.erp.pm.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 退料入库单仓位选择表(PmProductionEntryReturnPositionSel)实体类
 *
 * @author xiaokang
 * @since 2025-07-18 16:44:50
 */
@Setter
@Getter
@ToString
@TableName(value = "pm_production_return_entry_position_sel")
@ApiModel(value = "PmProductionReturnEntryPositionSel", description = "退料入库单仓位选择表-实体类")
public class PmProductionReturnEntryPositionSel implements Serializable {

    @Serial
    private static final long serialVersionUID = 638692376772629554L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long positionSelId;
    /**
     * 单据id
     */
    @ApiModelProperty("单据id")
    private Long orderId;
    /**
     * 单据与产品的关联id
     */
    @ApiModelProperty("单据与产品的关联id")
    private Long pdRelatedId;
    /**
     * 仓位id
     */
    @ApiModelProperty("仓位id")
    private Long positionId;

    /**
     * WMS 可退来源批次稳定键。
     */
    @ApiModelProperty("WMS可退来源批次稳定键")
    @NotBlank(message = "{NotBlank.PmProductionReturnEntryPositionSel.sourceReturnableBatchKey}")
    private String sourceReturnableBatchKey;

    /**
     * 原实际出库仓库类型。
     */
    @ApiModelProperty("原实际出库仓库类型")
    private Integer sourceWarehouseType;

    /**
     * 原系统批次号。
     */
    @ApiModelProperty("原系统批次号")
    private String sourceSystemBatchNo;

    /**
     * 原系统批次类型。
     */
    @ApiModelProperty("原系统批次类型")
    private Integer sourceSystemBatchType;

    /**
     * 原外部批次号。
     */
    @ApiModelProperty("原外部批次号")
    private String sourceExternalBatchNo;

    /**
     * 原生产日期。
     */
    @ApiModelProperty("原生产日期")
    private LocalDate sourceProductionDate;

    /**
     * 原失效日期。
     */
    @ApiModelProperty("原失效日期")
    private LocalDate sourceExpiryDate;

    /**
     * WMS 实际退料入库系统批次号。
     */
    @ApiModelProperty("WMS实际退料入库系统批次号")
    private String systemBatchNo;

    /**
     * WMS 实际退料入库系统批次来源类型。
     */
    @ApiModelProperty("WMS实际退料入库系统批次来源类型")
    private Integer systemBatchType;

    /**
     * WMS 实际退料入库外部批次号。
     */
    @ApiModelProperty("WMS实际退料入库外部批次号")
    private String externalBatchNo;

    /**
     * WMS 实际退料入库生产日期。
     */
    @ApiModelProperty("WMS实际退料入库生产日期")
    private LocalDate productionDate;

    /**
     * WMS 实际退料入库失效日期。
     */
    @ApiModelProperty("WMS实际退料入库失效日期")
    private LocalDate expiryDate;

    /**
     * 保存或提交时的净实际出库数量快照。
     */
    @ApiModelProperty("净实际出库数量快照")
    private BigDecimal actualShipmentQuantitySnapshot;

    /**
     * 保存或提交时的有效已退数量快照。
     */
    @ApiModelProperty("有效已退数量快照")
    private BigDecimal returnedQuantitySnapshot;

    /**
     * 保存或提交时的可退数量快照。
     */
    @ApiModelProperty("可退数量快照")
    private BigDecimal returnableQuantitySnapshot;
    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private BigDecimal count;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 仓位编码
     */
    @ApiModelProperty("仓位编码")
    @TableField(exist = false)
    private String positionCode;

    /**
     * 区域id
     */
    @ApiModelProperty(value = "区域id", hidden = true)
    @TableField(exist = false)
    private Long warehouseAreaId;

    /**
     * 货架id
     */
    @ApiModelProperty(value = "货架id", hidden = true)
    @TableField(exist = false)
    private Long warehouseShelfId;

    /**
     * 区域名称
     */
    @ApiModelProperty(value = "区域名称", hidden = true)
    @TableField(exist = false)
    private String warehouseAreaName;

    /**
     * 货架名称
     */
    @ApiModelProperty(value = "货架名称", hidden = true)
    @TableField(exist = false)
    private String warehouseShelfName;

}
