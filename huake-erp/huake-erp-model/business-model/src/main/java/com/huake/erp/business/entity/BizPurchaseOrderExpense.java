package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购订单相关费用信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购订单相关费用信息实体类")
@TableName("biz_purchase_order_expense")
public class BizPurchaseOrderExpense implements Serializable {

    @Serial
    private static final long serialVersionUID = 6321739693978520235L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id，新增忽略")
    private Long id;
    /**
     * 采购订单id
     */
    @TableField("purchase_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseId;
    /**
     * 费用信息id
     */
    @TableField("expense_id")
    @ApiModelProperty("费用信息id")
    private Long expenseId;
    /**
     * 费用名称
     */
    @TableField("expense_name")
    @ApiModelProperty("费用名称")
    private String expenseName;
    /**
     * 结算方式id
     */
    @TableField("clearing_form_id")
    @ApiModelProperty("结算方式id")
    private Long clearingFormId;
    /**
     * 结算方式
     */
    @TableField("clearing_form")
    @ApiModelProperty("结算方式")
    private String clearingForm;
    /**
     * 收款单位
     */
    @TableField("payee")
    @ApiModelProperty("收款单位")
    private String payee;
    /**
     * 金额
     */
    @TableField("amount")
    @ApiModelProperty("金额")
    private BigDecimal amount;
    /**
     * 备注
     */
    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;
    /**
     * 租户号
     */
    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

}
