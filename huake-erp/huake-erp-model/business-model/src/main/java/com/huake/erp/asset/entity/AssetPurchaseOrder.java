package com.huake.erp.asset.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 资产采购单
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_purchase_order")
@ApiModel(value = "AssetPurchaseOrder对象", description = "资产采购单")
public class AssetPurchaseOrder extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "purchase_order_id", type = IdType.ASSIGN_ID)
    private Long purchaseOrderId;

    /**
    * 采购单号 ZCCG-日期-流水
    */
    @ApiModelProperty(value = "采购单号 ZCCG-日期-流水")
    @TableField("bill_code")
    private String billCode;

    /**
    * 单据日期（列表默认倒序键之一）
    */
    @ApiModelProperty(value = "单据日期（列表默认倒序键之一）")
    @TableField("bill_date")
    private Date billDate;

    /**
    * 制单人id
    */
    @ApiModelProperty(value = "制单人id")
    @TableField("prepared_by")
    private Long preparedBy;

    /**
    * 制单人姓名
    */
    @ApiModelProperty(value = "制单人姓名")
    @TableField("prepared_name")
    private String preparedName;

    /**
    * 制单人部门
    */
    @ApiModelProperty(value = "制单人部门")
    @TableField("prepared_dept_id")
    private Long preparedDeptId;

    /**
    * 制单人部门
    */
    @ApiModelProperty(value = "制单人部门")
    @TableField("prepared_dept_name")
    private String preparedDeptName;

    /**
    * 需求人
    */
    @ApiModelProperty(value = "需求人")
    @TableField("require_user_id")
    private Long requireUserId;

    /**
    * 需求人名称
    */
    @ApiModelProperty(value = "需求人名称")
    @TableField("require_user_name")
    private String requireUserName;

    /**
    * 需求人部门
    */
    @ApiModelProperty(value = "需求人部门")
    @TableField("require_dept_id")
    private Long requireDeptId;

    /**
    * 需求人部门名称
    */
    @ApiModelProperty(value = "需求人部门名称")
    @TableField("require_dept_name")
    private String requireDeptName;

    /**
    * 期望到货日期
    */
    @ApiModelProperty(value = "期望到货日期")
    @TableField("expect_arrival_date")
    private Date expectArrivalDate;

    /**
    * 订单总额=Σ明细采购金额（D-05 自动汇总冗余存储）
    */
    @ApiModelProperty(value = "订单总额=Σ明细采购金额（D-05 自动汇总冗余存储）")
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
    * 供货商id
    */
    @ApiModelProperty(value = "供货商id")
    @TableField("supplier_id")
    private Long supplierId;

    /**
    * 供货商名称
    */
    @ApiModelProperty(value = "供货商名称")
    @TableField("supplier_name")
    private String supplierName;

    /**
    * 联系人（供应商带出可改）
    */
    @ApiModelProperty(value = "联系人（供应商带出可改）")
    @TableField("contact_name")
    private String contactName;

    @TableField("contact_phone")
    private String contactPhone;

    /**
    * 采购渠道 1电子商城 2实体渠道 3其他
    */
    @ApiModelProperty(value = "采购渠道 1电子商城 2实体渠道 3其他")
    @TableField("purchase_channel")
    private Integer purchaseChannel;

    /**
    * 采购方式（同档案枚举）
    */
    @ApiModelProperty(value = "采购方式（同档案枚举）")
    @TableField("purchase_method")
    private Integer purchaseMethod;

    /**
    * 紧急程度 1正常 2加急 3非常紧急
    */
    @ApiModelProperty(value = "紧急程度 1正常 2加急 3非常紧急")
    @TableField("urgency")
    private Integer urgency;

    /**
    * 入库状态 0未入库 1部分入库 2全部入库（入库单回写，人工不可改）
    */
    @ApiModelProperty(value = "入库状态 0未入库 1部分入库 2全部入库（入库单回写，人工不可改）")
    @TableField("entry_status")
    private Integer entryStatus;

    @TableField("remark")
    private String remark;

    /**
    * 审批流模型id（Pcs，<=0 表示未开审批）
    */
    @ApiModelProperty(value = "审批流模型id（Pcs，<=0 表示未开审批）")
    @TableField("instance_id")
    private Long instanceId;

    /**
    * 审批状态（PcsFlowStateEnum，setStateColumn 自动回写）
    */
    @ApiModelProperty(value = "审批状态（PcsFlowStateEnum，setStateColumn 自动回写）")
    @TableField("flow_status")
    private Integer flowStatus;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;


}
