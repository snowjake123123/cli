package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 计划盘点单相关产品信息表;
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ApiModel("计划盘点单相关产品信息表")
@TableName("wms_inventory_check_product")
public class WmsInventoryCheckProduct implements Serializable {
    @Serial
    private static final long serialVersionUID = 4138541082519286306L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 计划单id
     */
    @TableField("plan_id")
    @ApiModelProperty("计划单id")
    private Long planId;
    /**
     * 产品id
     */
    @TableField("pd_id")
    @ApiModelProperty("产品id")
    @NotNull(message = "{NotNull.WmsInventoryCheckProduct.pdId}")
    private Long pdId;
    /**
     * 产品skuPdId
     */
    @ApiModelProperty("产品skuPdId")
    @NotNull(message = "{NotNull.WmsInventoryCheckProduct.skuPdId}")
    private Long skuPdId;
    /**
     * 产品sku编码
     */
    @ApiModelProperty("产品sku编码")
    private String skuPdCode;
    /**
     * 产品编码
     */
    @TableField("pd_code")
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * 产品缩略图
     */
    @TableField(exist = false)
    @ApiModelProperty("产品缩略图")
    private String pdMainPath;
    /**
     * 产品名称
     */
    @TableField("pd_cn_name")
    @ApiModelProperty("产品名称")
    private String pdCnName;
    /**
     * 产品中文规格
     */
    @TableField("specs_cn_name")
    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 产品中文型号
     */
    @TableField("pd_cn_model")
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 账面总数量
     */
    @TableField("book_volume")
    @ApiModelProperty("账面总数量")
    private BigDecimal bookVolume;
    /**
     * 实盘总数量
     */
    @TableField("actual_volume")
    @ApiModelProperty("实盘总数量")
    private BigDecimal actualVolume;
    /**
     * 计量单位名称
     */
    @TableField("meter_unit_name")
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;
    /**
     * 生产批次号
     */
    @TableField("batch_no")
    @ApiModelProperty("生产批次号")
    private String batchNo;
    /**
     * 仓库id
     */
    @TableField("warehouse_id")
    @ApiModelProperty("仓库id")
    private Long warehouseId;
    /**
     * 仓库名称
     */
    @TableField("warehouse_name")
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 盘盈总数
     */
    @TableField("profit_volume")
    @ApiModelProperty("盘盈总数")
    private BigDecimal profitVolume;
    /**
     * 盘亏总数
     */
    @TableField("shortages_volume")
    @ApiModelProperty("盘亏总数")
    private BigDecimal shortagesVolume;
    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 盘点人
     */
    @TableField("checker_name")
    @ApiModelProperty("盘点人")
    private String checkerName;
    /**
     * 租户号
     */
    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;


}
