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
 * 资产处置单
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("asset_dispose_order")
@ApiModel(value = "AssetDisposeOrder对象", description = "资产处置单")
public class AssetDisposeOrder extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
    * 主键（雪花）
    */
    @ApiModelProperty(value = "主键（雪花）")
    @TableId(value = "dispose_order_id", type = IdType.ASSIGN_ID)
    private Long disposeOrderId;

    /**
    * 处置单号 ZCCZ-日期-流水
    */
    @ApiModelProperty(value = "处置单号 ZCCZ-日期-流水")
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
    * 制单人部门名称
    */
    @ApiModelProperty(value = "制单人部门名称")
    @TableField("prepared_dept_name")
    private String preparedDeptName;

    /**
    * 处置日期（资产实际退出/变卖日期）
    */
    @ApiModelProperty(value = "处置日期（资产实际退出/变卖日期）")
    @TableField("dispose_date")
    private Date disposeDate;

    /**
    * 执行人id
    */
    @ApiModelProperty(value = "执行人id")
    @TableField("exec_user_id")
    private Long execUserId;

    /**
    * 执行人姓名
    */
    @ApiModelProperty(value = "执行人姓名")
    @TableField("exec_user_name")
    private String execUserName;

    /**
    * 处置总额=Σ明细处置金额
    */
    @ApiModelProperty(value = "处置总额=Σ明细处置金额")
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
    * 累计已收金额（其他收款单审核后按源单回写）
    */
    @ApiModelProperty(value = "累计已收金额（其他收款单审核后按源单回写）")
    @TableField("received_amount")
    private BigDecimal receivedAmount;

    /**
    * 收款状态 0未收款 1部分收款 2全部收款（AssetSettleStatusEnum）
    */
    @ApiModelProperty(value = "收款状态 0未收款 1部分收款 2全部收款")
    @TableField("settle_status")
    private Integer settleStatus;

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
