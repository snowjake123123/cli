package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 其它出入库产品行的公共字段。
 *
 * <p>不承载数量和批次字段，入库、出库分别在自己的产品实体中维护。</p>
 *
 * @author kimi
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel(value = "WmsOtherProduct", description = "其它出入库产品行公共字段")
public abstract class WmsOtherProduct implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 关联单据ID。
     */
    @ApiModelProperty("关联单据ID")
    private Long orderId;
    /**
     * 产品ID。
     */
    @ApiModelProperty("产品ID")
    private Long pdId;
    /**
     * 产品编码。
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * SKU产品ID。
     */
    @ApiModelProperty("SKU产品ID")
    private Long skuPdId;
    /**
     * SKU编码。
     */
    @ApiModelProperty("SKU编码")
    private String skuPdCode;
    /**
     * 产品主图地址，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("产品主图地址")
    private String pdMainPath;
    /**
     * 产品中文名称。
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;
    /**
     * 产品中文型号。
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 中文规格。
     */
    @ApiModelProperty("中文规格")
    private String specsCnName;
    /**
     * 补充规格。
     */
    @ApiModelProperty("补充规格")
    private String replenishSpecs;
    /**
     * 产品英文名称。
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;
    /**
     * 产品英文型号。
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 英文规格。
     */
    @ApiModelProperty("英文规格")
    private String specsEnName;
    /**
     * 计量单位。
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 仓库ID，仅用于展示和库存查询。
     */
    @TableField(exist = false)
    @ApiModelProperty("仓库ID")
    private Long warehouseId;
    /**
     * 仓库名称，仅用于展示。
     */
    @TableField(exist = false)
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 备注。
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 供应商ID。
     */
    @ApiModelProperty("供应商ID")
    private Long supplierId;
    /**
     * 供应商名称。
     */
    @ApiModelProperty("供应商名称")
    private String supplierName;
    /**
     * 租户ID。
     */
    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    public String groupBySkuPdWhs() {
        return "" + skuPdId + warehouseId;
    }

    public String groupBySkuPdWhsPos(Long positionId) {
        return "" + skuPdId + warehouseId + positionId;
    }
}
