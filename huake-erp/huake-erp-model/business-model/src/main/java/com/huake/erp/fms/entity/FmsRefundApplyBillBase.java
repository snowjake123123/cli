package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 退款申请单基础信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("退款申请单基础信息表")
@TableName("fms_refund_apply_bill_base")
public class FmsRefundApplyBillBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 3267201078331290453L;

    @TableId(value = "bill_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("单据id")
    private Long billId;

    @TableField("bill_code")
    @ApiModelProperty("单据编号")
    private String billCode;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @TableField("bill_status")
    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @TableField("refund_status")
    @ApiModelProperty("退款状态")
    private Integer refundStatus;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @TableField("flow_status")
    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @TableField("dept_id")
    @ApiModelProperty("申请部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("申请部门名称")
    private String deptName;

    @TableField("refund_amount")
    @ApiModelProperty("退款总额")
    private BigDecimal refundAmount;

    @TableField("base_currency_amount")
    @ApiModelProperty("本位币")
    private BigDecimal baseCurrencyAmount;

    @TableField("currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("source_order_type")
    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    @TableField("source_order_code")
    private String sourceOrderCode;

    @TableField("account_id")
    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @TableField("account_name")
    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @TableField("bank_account")
    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @TableField("bank_of_deposit")
    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @TableField("remark")
    @ApiModelProperty("退款事由")
    private String remark;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名（申请人）")
    private String createName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("submit_date")
    @ApiModelProperty("提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

}
