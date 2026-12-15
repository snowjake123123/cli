package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 其它入库、其它出库仓位明细公共字段。
 *
 * <p>不映射独立数据表，具体表由入库、出库仓位实体分别映射。</p>
 *
 * @author kimi
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel(value = "WmsOtherPositionSel", description = "其它出入库仓位明细公共字段")
public abstract class WmsOtherPositionSel implements Serializable {
    /**
     * 仓位明细主键。
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("仓位明细主键")
    private Long positionSelId;
    /**
     * 关联产品行ID。
     */
    @ApiModelProperty("关联产品行ID")
    private Long orderRelatedId;
    /**
     * 本次出入库数量。
     */
    @ApiModelProperty("本次出入库数量")
    private BigDecimal count;
    /**
     * 仓位库存数量，仅用于展示。
     *
     * <p>其他出库场景口径为该仓位可用库存（最大可使用量）。</p>
     */
    @ApiModelProperty("仓位可用库存数量")
    private BigDecimal avlCount;
    /**
     * 仓位编码，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("仓位编码")
    private String positionCode;
    /**
     * 库区ID，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("库区ID")
    private Long warehouseAreaId;
    /**
     * 库区名称，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("库区名称")
    private String warehouseAreaName;
    /**
     * 货架ID，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("货架ID")
    private Long warehouseShelfId;
    /**
     * 货架名称，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("货架名称")
    private String warehouseShelfName;
    /**
     * 租户ID。
     */
    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;
    /**
     * 仓位层级。
     */
    @ApiModelProperty("仓位层级")
    private Integer layer;
}
