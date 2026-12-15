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
import java.util.Date;

/**
 * 资产档案采购信息
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("asset_info_purchase")
@ApiModel(value = "AssetInfoPurchase对象", description = "资产档案采购信息")
public class AssetInfoPurchase implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 资产档案采购信息主键id
    */
    @ApiModelProperty(value = "资产档案采购信息主键id")
    @TableId(value = "asset_purchase_id", type = IdType.ASSIGN_ID)
    private Long assetPurchaseId;

    /**
    * 资产档案id
    */
    @ApiModelProperty(value = "资产档案id")
    @TableField("asset_id")
    private Long assetId;

    /**
    * 采购人
    */
    @ApiModelProperty(value = "采购人")
    @TableField("purchase_user_id")
    private Long purchaseUserId;

    /**
    * 采购人名称
    */
    @ApiModelProperty(value = "采购人名称")
    @TableField("purchase_user_name")
    private String purchaseUserName;

    /**
    * 采购部门
    */
    @ApiModelProperty(value = "采购部门")
    @TableField("purchase_dept_id")
    private Long purchaseDeptId;

    /**
    * 采购部门名称
    */
    @ApiModelProperty(value = "采购部门名称")
    @TableField("purchase_dept_name")
    private String purchaseDeptName;

    /**
    * 供应商id（bp 供货商档案）
    */
    @ApiModelProperty(value = "供应商id（bp 供货商档案）")
    @TableField("supplier_id")
    private Long supplierId;

    /**
    * 供应商名称快照
    */
    @ApiModelProperty(value = "供应商名称快照")
    @TableField("supplier_name")
    private String supplierName;

    /**
    * 联系人
    */
    @ApiModelProperty(value = "联系人")
    @TableField("contact_name")
    private String contactName;

    /**
    * 联系方式
    */
    @ApiModelProperty(value = "联系方式")
    @TableField("contact_phone")
    private String contactPhone;

    /**
    * 采购渠道 1电子商城 2实体渠道 3其他
    */
    @ApiModelProperty(value = "采购渠道 1电子商城 2实体渠道 3其他")
    @TableField("purchase_channel")
    private Integer purchaseChannel;

    /**
    * 采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购
    */
    @ApiModelProperty(value = "采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购")
    @TableField("purchase_method")
    private Integer purchaseMethod;

    /**
    * 采购单价
    */
    @ApiModelProperty(value = "采购单价")
    @TableField("purchase_price")
    private BigDecimal purchasePrice;

    /**
    * SN序列号（不做唯一性校验；无SN件为NULL，空串一律转NULL）
    */
    @ApiModelProperty(value = "SN序列号（不做唯一性校验；无SN件为NULL，空串一律转NULL）")
    @TableField("sn")
    private String sn;

    /**
    * 出厂日期
    */
    @ApiModelProperty(value = "出厂日期")
    @TableField("factory_date")
    private Date factoryDate;

    /**
    * 购置日期
    */
    @ApiModelProperty(value = "购置日期")
    @TableField("purchase_date")
    private Date purchaseDate;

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
