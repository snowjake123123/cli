package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.validation.InsertGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 付款申请单关联订单信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-25
 */
@Getter
@Setter
@ToString
@ApiModel("付款申请单关联订单信息表")
@TableName("fms_apply_bill_relation_order")
public class FmsApplyBillRelationOrder implements Serializable {
    @Serial
    private static final long serialVersionUID = -611288900948043736L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("bill_id")
    @ApiModelProperty("申请单id(付款/退款)")
    private Long billId;

    @TableField("bill_type")
    @ApiModelProperty("申请单类型（26：付款，51：退款）")
    private Integer billType;

    @TableField("relation_id")
    @ApiModelProperty("关联订单id")
    private Long relationId;

    @TableField("relation_code")
    @ApiModelProperty("关联订单编号")
    private String relationCode;

    @TableField("relation_bill_type")
    @ApiModelProperty("关联单据类型（BizSourceBillTypeEnum）")
    private Integer relationBillType;

    @TableField(exist = false)
    @ApiModelProperty("关联单据类型（BizSourceBillTypeEnum）")
    private String relationBillTypeName;

    @TableField("relation_by")
    @ApiModelProperty("关联订单制单人")
    private String relationBy;

    @TableField("relation_by_id")
    @ApiModelProperty("关联订单制单人id")
    private Long relationById;

    @TableField("relation_customer_id")
    @ApiModelProperty("关联订单客户id")
    private Long relationCustomerId;

    @ApiModelProperty("原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    @TableField("relation_currency")
    @ApiModelProperty("关联订单币别名称")
    private String relationCurrency;

    @TableField("relation_amount")
    @ApiModelProperty("关联订单金额")
    private BigDecimal relationAmount;

    @ApiModelProperty(value = "关联订单本位币金额")
    private BigDecimal baseCurrencyAmount;

    @TableField(exist = false)
    @ApiModelProperty("已收金额")
    private BigDecimal receivedAmount;

    @TableField(exist = false)
    @ApiModelProperty("已退金额")
    private BigDecimal refundedAmount;

    @TableField("apply_amount")
    @ApiModelProperty("申请金额")
    private BigDecimal applyAmount;

    @TableField("is_tax")
    @ApiModelProperty("是否含税")
    private Boolean tax;

    @TableField("refund_explain")
    @ApiModelProperty("退款说明")
    private String refundExplain;

    @TableField("is_cancel")
    @ApiModelProperty("是否作废/关闭，0正常，1已作废，2关闭")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();

    @TableField("cancel_time")
    @ApiModelProperty("作废时间")
    private Date cancelTime;

    @ApiModelProperty(value = "订单冻结状态 0 未冻结1 已冻结")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField("delete_flag")
    @TableLogic
    private Integer deleteFlag;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

    @ApiModelProperty("实付金额")
    @TableField(exist = false)
    private BigDecimal actualAmount;

    @TableField(exist = false)
    @ApiModelProperty("费用信息集合")
    @NotEmpty(groups = InsertGroup.class, message = "{NotEmpty.FmsApplyBillRelationOrder.relationExpenses}")
    private List<FmsApplyBillRelationExpense> relationExpenses;

    @ApiModelProperty("是否是采购费")
    @TableField("is_pur_expense")
    private Boolean isPurExpense;
    @TableField(exist = false)
    @ApiModelProperty("是否已红冲")
    private Boolean isRedFlush;
    @TableField("actual_payment_status")
    @ApiModelProperty("实付款状态：0未付款，1已付款，2已扣除，3已红冲")
    private Integer actualPaymentStatus;

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编码")
    private String saleOrderCode;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

}
