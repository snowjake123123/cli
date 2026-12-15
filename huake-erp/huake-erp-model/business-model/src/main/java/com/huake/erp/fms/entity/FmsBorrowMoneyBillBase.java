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
 * 借款单基础信息PO
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("借款单基础信息PO")
@TableName("fms_borrow_money_bill_base")
public class FmsBorrowMoneyBillBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = -6523919568169507804L;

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

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @TableField("dept_id")
    @ApiModelProperty("借款部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("借款部门名称")
    private String deptName;

    @TableField("account_name")
    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @TableField("bank_account")
    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @TableField("borrow_amount")
    @ApiModelProperty("借款金额")
    private BigDecimal borrowAmount;

    @TableField("borrow_balance")
    @ApiModelProperty("借款余额")
    private BigDecimal borrowBalance;

    @TableField("settlement_mode_id")
    @ApiModelProperty("结算方式id")
    private Long settlementModeId;

    @TableField("settlement_mode")
    @ApiModelProperty("结算方式")
    private String settlementMode;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @TableField("currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("purpose")
    @ApiModelProperty("用途")
    private String purpose;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("create_name")
    @ApiModelProperty("创建人名称（借款人）")
    private String createName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("base_currency_amount")
    @ApiModelProperty("本位币")
    private BigDecimal baseCurrencyAmount;

    @TableField("is_tax")
    @ApiModelProperty("是否含税")
    private Boolean tax;

}
