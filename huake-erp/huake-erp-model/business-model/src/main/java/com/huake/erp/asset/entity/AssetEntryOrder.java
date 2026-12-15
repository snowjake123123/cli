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

import java.util.Date;

/**
 * 资产入库单
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_entry_order")
@ApiModel(value = "AssetEntryOrder对象", description = "资产入库单")
public class AssetEntryOrder extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "entry_id", type = IdType.ASSIGN_ID)
    private Long entryId;

    /**
    * 入库单号 ZCRK-日期-流水
    */
    @ApiModelProperty(value = "入库单号 ZCRK-日期-流水")
    @TableField("bill_code")
    private String billCode;

    /**
    * 单据日期
    */
    @ApiModelProperty(value = "单据日期")
    @TableField("bill_date")
    private Date billDate;

    /**
    * 制单人id
    */
    @ApiModelProperty(value = "制单人id")
    @TableField("prepared_by")
    private Long preparedBy;

    /**
    * 制单人名称
    */
    @ApiModelProperty(value = "制单人名称")
    @TableField("prepared_name")
    private String preparedName;

    /**
    * 制单人部门
    */
    @ApiModelProperty(value = "制单人部门")
    @TableField("prepared_dept_id")
    private Long preparedDeptId;

    /**
    * 制单人部门名称
    */
    @ApiModelProperty(value = "制单人部门名称")
    @TableField("prepared_dept_name")
    private String preparedDeptName;

    /**
    * 入库类型 1采购入库 2调拨入库 3盘盈入库 4捐赠入库（D-04；1 必须关联 order_id，2/3/4 禁用）
    */
    @ApiModelProperty(value = "入库类型 1采购入库 2调拨入库 3盘盈入库 4捐赠入库（D-04；1 必须关联 order_id，2/3/4 禁用）")
    @TableField("entry_type")
    private Integer entryType;

    /**
    * 入库日期
    */
    @ApiModelProperty(value = "入库日期")
    @TableField("entry_date")
    private Date entryDate;

    /**
    * 购置日期（采购单带出/人工，≤入库日期）
    */
    @ApiModelProperty(value = "购置日期（采购单带出/人工，≤入库日期）")
    @TableField("purchase_date")
    private Date purchaseDate;

    /**
    * 验收人
    */
    @ApiModelProperty(value = "验收人")
    @TableField("accept_user_id")
    private Long acceptUserId;

    /**
    * 验收人名称
    */
    @ApiModelProperty(value = "验收人名称")
    @TableField("accept_user_name")
    private String acceptUserName;

    /**
    * 验收人部门
    */
    @ApiModelProperty(value = "验收人部门")
    @TableField("accept_dept_id")
    private Long acceptDeptId;

    /**
    * 验收人部门名称
    */
    @ApiModelProperty(value = "验收人部门名称")
    @TableField("accept_dept_name")
    private String acceptDeptName;

    /**
    * 源单id（采购入库时为 asset_purchase_order.purchase_order_id）
    */
    @ApiModelProperty(value = "源单id（采购入库时为 asset_purchase_order.purchase_order_id）")
    @TableField("source_bill_id")
    private Long sourceBillId;

    /**
    * 源单编号
    */
    @ApiModelProperty(value = "源单编号")
    @TableField("source_bill_code")
    private String sourceBillCode;

    /**
    * 源单类型（BizSourceBillTypeEnum，194=资产采购单；拆单判据）
    */
    @ApiModelProperty(value = "源单类型（BizSourceBillTypeEnum，194=资产采购单；拆单判据）")
    @TableField("source_bill_type")
    private Integer sourceBillType;

    /**
    * 供货商（采购单带出）
    */
    @ApiModelProperty(value = "供货商（采购单带出）")
    @TableField("supplier_id")
    private Long supplierId;

    @TableField("supplier_name")
    private String supplierName;

    @TableField("contact_name")
    private String contactName;

    @TableField("contact_phone")
    private String contactPhone;

    /**
    * 拆单来源入库单（自引用，无法与被引用主键同名，取变体；普通新增为空）
    */
    @ApiModelProperty(value = "拆单来源入库单（自引用，无法与被引用主键同名，取变体；普通新增为空）")
    @TableField("split_from_entry_id")
    private Long splitFromEntryId;

    @TableField("remark")
    private String remark;

    /**
    * 审批流模型id
    */
    @ApiModelProperty(value = "审批流模型id")
    @TableField("instance_id")
    private Long instanceId;

    /**
    * 审批状态（PcsFlowStateEnum）
    */
    @ApiModelProperty(value = "审批状态（PcsFlowStateEnum）")
    @TableField("flow_status")
    private Integer flowStatus;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;


}
