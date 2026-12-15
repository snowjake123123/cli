package com.huake.erp.business.entity.pd.snapshot;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单SKU产品快照表
 *
 * @author xiaokang
 * @since 2025-04-21
 */

@Getter
@Setter
@EqualsAndHashCode
@TableName(value = "biz_product_sku_snapshot")
@ApiModel(value = "BizProductSkuSnapshot对象", description = "订单SKU产品快照表")
public class BizProductSkuSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "sku_snapshot_id", type = IdType.ASSIGN_ID)
    private Long skuSnapshotId;

    /**
     * SPU快照ID
     */
    @ApiModelProperty(value = "SPU快照ID")
    private Long spuSnapshotId;

    /**
     * 产品ID，取自关联的SPU快照，不在SKU快照表单独存储。
     */
    @TableField(exist = false)
    private Long pdId;

    /**
     * SKU产品ID
     */
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    /**
     * SKU编码
     */
    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    /**
     * 供货商ID
     */
    @ApiModelProperty(value = "供货商ID")
    private Long supplierId;

    /**
     * 供货商名称
     */
    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    /**
     * 供货商名称
     */
    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    /**
     * 供货商类型
     */
    @ApiModelProperty(value = "供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    /**
     * 供货等级
     */
    @ApiModelProperty(value = "供货等级")
    private Integer supplyGrade;

    /**
     * 补充规格
     */
    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    /**
     * 厂家货号
     */
    @ApiModelProperty("厂家货号")
    private String manufacturerNo;

    /**
     * 生产周期
     */
    @ApiModelProperty("生产周期")
    private String productionCycle;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String skuPdRemark;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
