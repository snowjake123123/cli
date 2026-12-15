package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 委外订单-基础信息
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("pm_outsourcing_order")
@ApiModel(value = "PmOutsourcingOrder对象", description = "委外订单-基础信息")
public class PmOutsourcingOrder extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ApiModelProperty(value = "主键")
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    private Long orderId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @TableField("bill_code")
    @Size(max = 64, message = "{Size.PmOutsourcingOrder.billCode}")
    private String billCode;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @TableField("bill_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 单据状态 -2 关闭中 -1 冻结中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废
     */
    @ApiModelProperty(value = "单据状态 -2 关闭中 -1 冻结中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废")
    @TableField("bill_status")
    private Integer billStatus;

    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    @TableField("instance_id")
    private Long instanceId;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    @TableField("flow_status")
    private Integer flowStatus;

    /**
     * 冻结状态 0未冻结，1冻结
     */
    @ApiModelProperty(value = "冻结状态 0未冻结，1冻结")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    /**
     * 销售订单类型：12-内销订单, 13-出口订单
     */
    @ApiModelProperty(value = "销售订单类型：12-内销订单, 13-出口订单")
    @TableField("sale_type")
    private Integer saleType;

    /**
     * 销售订单id
     */
    @ApiModelProperty(value = "销售订单id")
    @TableField("sale_id")
    private Long saleId;

    /**
     * 销售订单编号
     */
    @ApiModelProperty(value = "销售订单编号")
    @TableField("sale_code")
    private String saleCode;

    /**
     * 销售订单制单人id
     */
    @ApiModelProperty(value = "销售订单制单人id")
    @TableField("sale_create_by")
    private Long saleCreateBy;

    /**
     * 销售源制单人名称
     */
    @ApiModelProperty(value = "销售源制单人名称")
    @TableField("sale_create_name")
    private String saleCreateName;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;

    /**
     * 源单类型： 7-PRODUCTION_TASK_SHEET, 76-供货计划单, 112-委外订单
     */
    @ApiModelProperty(value = "源单类型： 7-PRODUCTION_TASK_SHEET, 76-供货计划单, 112-委外订单")
    @TableField("source_order_type")
    private Integer sourceOrderType;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    @TableField("source_order_code")
    private String sourceOrderCode;

    /**
     * 制单人
     */
    @ApiModelProperty(value = "源制单人")
    @TableField("source_order_prepared_by")
    private Long sourceOrderPreparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    @TableField("source_order_prepared_name")
    private String sourceOrderPreparedName;

    @TableField("freeze_rel_order_id")
    @ApiModelProperty("库存冻结关联订单id")
    private Long freezeRelOrderId;

    @TableField("freeze_rel_order_code")
    @ApiModelProperty("库存冻结关联订单编码")
    private String freezeRelOrderCode;

    @TableField("freeze_rel_order_type")
    @ApiModelProperty("库存冻结关联订单类型")
    private Integer freezeRelOrderType;

    @TableField("freeze_rel_create_by")
    @ApiModelProperty("库存冻结关联订单制单人id")
    private Long freezeRelCreateBy;

    @TableField("freeze_rel_create_name")
    @ApiModelProperty("库存冻结关联订单制单人名称")
    private String freezeRelCreateName;


    /**
     * 委外部门id
     */
    @ApiModelProperty(value = "委外部门id")
    @TableField("outsourcing_dept_id")
    private Long outsourcingDeptId;

    /**
     * 委外部门名称
     */
    @ApiModelProperty(value = "委外部门名称")
    @TableField("outsourcing_dept_name")
    private String outsourcingDeptName;

    /**
     * 委外单位id
     */
    @ApiModelProperty(value = "委外单位id")
    @TableField("supplier_id")
    private Long supplierId;

    /**
     * 委外单位名称
     */
    @ApiModelProperty(value = "委外单位名称")
    @TableField("supplier_name")
    private String supplierName;

    /**
     * 预计交货日期
     */
    @ApiModelProperty(value = "预计交货日期")
    @TableField("estimated_delivery_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;

    /**
     * 费用金额合计
     */
    @ApiModelProperty(value = "费用金额合计")
    @TableField("total_cost_amount")
    private BigDecimal totalCostAmount;

    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    @TableField("remark")
    private String remark;

    /**
     * 发料状态: 0 未发料 1 部分发料 2 已发料
     */
    @ApiModelProperty(value = "发料状态: 0 未发料 1 部分发料 2 已发料")
    @TableField("issue_material_status")
    private Integer issueMaterialStatus;

    /**
     * 入库状态: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态: 0 未入库 1 部分入库 2 已入库")
    @TableField("entry_status")
    private Integer entryStatus;

    /**
     * 付款状态 0 未付款 1 部分付款 2 已付款
     */
    @ApiModelProperty(value = "付款状态 0 未付款 1 部分付款 2 已付款")
    @TableField("payment_status")
    private Integer paymentStatus;

    /**
     * 来源 0 新建 1 自动生成
     */
    @ApiModelProperty(value = "来源 0 新建 1 自动生成")
    @TableField("source")
    private Integer source;

    /**
     * 制单人
     */
    @ApiModelProperty(value = "制单人")
    @TableField("prepared_by")
    private Long preparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    @TableField("prepared_name")
    private String preparedName;

    /**
     * 协作人
     */
    @ApiModelProperty(value = "协作人")
    @TableField(value = "cooperation_by", updateStrategy = FieldStrategy.ALWAYS)
    private Long cooperationBy;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;


}
