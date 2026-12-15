package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 生产领料单物料信息
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_production_requisition_material")
@ApiModel(value = "PmProductionRequisitionMaterial对象", description = "生产领料单物料信息")
public class PmProductionRequisitionMaterial extends BizCommonSkuSnapshotVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.PmProductionRequisitionMaterial.materialId}")
    private Long materialId;

    /**
     * 领料单主键id
     */
    @ApiModelProperty(value = "领料单主键id")
    @TableField("requisition_id")
    private Long requisitionId;

    /**
     * 生产任务单物料单id
     */
    @ApiModelProperty(value = "生产任务单物料单id")
    @TableField("production_material_id")
    @NotNull(message = "{NotNull.PmProductionRequisitionMaterial.productionMaterialId}")
    private Long productionMaterialId;

    /**
     * 领料数量
     */
    @ApiModelProperty(value = "领料数量")
    @TableField("material_quantity")
    private BigDecimal materialQuantity;

    /**
     * 剩余领料数量
     */
    @ApiModelProperty(value = "剩余领料数量")
    @TableField("residue_material_quantity")
    private BigDecimal residueMaterialQuantity;

    /**
     * 已领料数量
     */
    @ApiModelProperty(value = "已领料数量")
    @TableField("cease_material_quantity")
    private BigDecimal ceaseMaterialQuantity;

    /**
     * 退料数量
     */
    @ApiModelProperty(value = "退料数量")
    @TableField("refund_material_quantity")
    private BigDecimal refundMaterialQuantity;

    /**
     * 出库单价
     */
    @ApiModelProperty(value = "出库单价")
    @TableField("outbound_unit_price")
    private BigDecimal outboundUnitPrice;

    /**
     * 出库成本
     */
    @ApiModelProperty(value = "出库成本")
    @TableField("outbound_cost")
    private BigDecimal outboundCost;

    /**
     * 先进先出单价
     */
    @ApiModelProperty(value = "先进先出单价")
    @TableField("unit_price_FIFO")
    private BigDecimal unitPriceFIFO;

    /**
     * 移动加权平均单价
     */
    @ApiModelProperty(value = "移动加权平均单价")
    @TableField("unit_price_MWAM")
    private BigDecimal unitPriceMWAM;

    /**
     * 先进先出单价
     */
    @ApiModelProperty(value = "先进先出单价")
    @TableField("cost_FIFO")
    private BigDecimal costFIFO;

    /**
     * 移动加权平均单价
     */
    @ApiModelProperty(value = "移动加权平均单价")
    @TableField("cost_MWAM")
    private BigDecimal costMWAM;

    @TableField(exist = false)
    @ApiModelProperty("SKU快照ID")
    private Long skuSnapshotId;

    @TableField(exist = false)
    @ApiModelProperty("SPU快照ID")
    private Long spuSnapshotId;
}
