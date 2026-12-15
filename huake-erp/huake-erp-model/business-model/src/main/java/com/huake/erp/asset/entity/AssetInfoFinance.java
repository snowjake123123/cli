package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产档案财务信息
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_info_finance")
@ApiModel(value = "AssetInfoFinance对象", description = "资产档案财务信息")
public class AssetInfoFinance implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 资产档案管理主键id
    */
    @ApiModelProperty(value = "资产档案管理主键id")
    @TableId(value = "asset_finance_id", type = IdType.ASSIGN_ID)
    private Long assetFinanceId;

    /**
    * 资产档案id
    */
    @ApiModelProperty(value = "资产档案id")
    @TableField("asset_id")
    private Long assetId;

    /**
    * 原值
    */
    @ApiModelProperty(value = "原值")
    @TableField("original_value")
    private BigDecimal originalValue;

    /**
    * 折旧（累计）
    */
    @ApiModelProperty(value = "折旧（累计）")
    @TableField("depreciation")
    private BigDecimal depreciation;

    /**
    * 残值
    */
    @ApiModelProperty(value = "残值")
    @TableField("residual_value")
    private BigDecimal residualValue;

    /**
    * 净值
    */
    @ApiModelProperty(value = "净值")
    @TableField("net_value")
    private BigDecimal netValue;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
    * 租户id
    */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;


}
