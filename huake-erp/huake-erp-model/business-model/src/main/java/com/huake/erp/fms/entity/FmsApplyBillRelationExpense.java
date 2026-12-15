package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 付款申请单关联订单费用信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-16
 */
@Getter
@Setter
@ToString
@ApiModel("付款申请单关联订单费用信息实体类")
@TableName("fms_apply_bill_relation_expense")
public class FmsApplyBillRelationExpense implements Serializable {

    @Serial
    private static final long serialVersionUID = 8122601322393053625L;

    @TableId(value = "expense_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("费用详情id")
    private Long expenseId;

    @TableField("apply_bill_id")
    @ApiModelProperty("申请单id（付款/退款）")
    private Long applyBillId;

    @TableField("apply_bill_type")
    @ApiModelProperty("申请单类型（BizSourceBillTypeEnum）")
    private Integer applyBillType;

    @TableField("relation_bill_id")
    @ApiModelProperty("关联订单id")
    private Long relationBillId;

    @TableField("expense_type_id")
    @ApiModelProperty("费用id")
    private Long expenseTypeId;

    @TableField("expense_type_name")
    @ApiModelProperty("费用名称")
    private String expenseTypeName;

    @TableField("payment_method_id")
    @ApiModelProperty("付款方式id")
    private Long paymentMethodId;

    @TableField("payment_method_name")
    @ApiModelProperty("付款方式名称")
    private String paymentMethodName;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @TableField("collection_unit")
    @ApiModelProperty("收款单位")
    private String collectionUnit;

    @TableField("amount")
    @ApiModelProperty("金额")
    @NotNull(message = "{NotNull.FmsApplyBillRelationExpense.amount}")
    @Min(value = 0, message = "{Min.FmsApplyBillRelationExpense.amount}")
    private BigDecimal amount;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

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

}
