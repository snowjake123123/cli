package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
 * 付款单基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("付款单基础信息实体类")
@TableName("fms_payment_bill_base")
public class FmsPaymentBillBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 2563704262530418533L;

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
    @ApiModelProperty("单据状态;1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer billStatus;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("payment_time")
    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;
    @TableField("submit_date")
    @ApiModelProperty("提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @TableField("dept_id")
    @ApiModelProperty("部门id")
    private String deptId;

    @TableField("dept_name")
    @ApiModelProperty("部门名称")
    private String deptName;

    @TableField("applicant")
    @ApiModelProperty("申请人")
    private String applicant;

    @TableField("payable_amount")
    @ApiModelProperty("应付总额")
    private BigDecimal payableAmount;

    @TableField("base_currency_payable_amount")
    @ApiModelProperty("应付金额本位币")
    private BigDecimal baseCurrencyPayableAmount;

    @TableField("currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("actually_amount")
    @ApiModelProperty("实付总额")
    private BigDecimal actuallyAmount;

    @TableField("base_currency_actually_amount")
    @ApiModelProperty("实付金额本位币")
    private BigDecimal baseCurrencyActuallyAmount;
    @TableField("red_flush_amount")
    @ApiModelProperty("已红冲金额")
    private BigDecimal redFlushAmount;

    @ApiModelProperty("币别id")
    private Long actuallyCurrencyId;

    @ApiModelProperty("币别名称")
    private String actuallyCurrencyName;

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

    @TableField(value = "settlement_mode_id", updateStrategy = FieldStrategy.ALWAYS)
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

    @TableField(value = "payment_account_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("付款账户id")
    private String paymentAccountId;

    @TableField("payment_account_name")
    @ApiModelProperty("付款账户")
    private String paymentAccountName;

    @TableField("payment_bank")
    @ApiModelProperty("付款银行")
    private String paymentBank;

    @TableField("payment_account_number")
    @ApiModelProperty("付款账号")
    private String paymentAccountNumber;

    @TableField("source_bill_id")
    @ApiModelProperty("源单id，多个以逗号分隔")
    private String sourceBillId;

    @ApiModelProperty("源单id,合并后此数据为null")
    @TableField("source_id")
    private Long sourceId;

    @TableField("source_bill_code")
    @ApiModelProperty("源单编号，多个以逗号分隔")
    private String sourceBillCode;

    @TableField("source_bill_type")
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @TableField("remark")
    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名（制单人）")
    private String createName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("是否合并单")
    private Boolean isSubBill = Boolean.FALSE;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
    /**
     * 是否红单 0 否 1 是
     */
    @ApiModelProperty(value = "是否红单 0 否 1 是")
    private Boolean isRedBill = Boolean.FALSE;

    @TableField("red_source_bill_id")
    @ApiModelProperty("冲红源单id")
    private Long redSourceBillId;

    @TableField("red_source_bill_code")
    @ApiModelProperty("冲红源单编号")
    private String redSourceBillCode;

    @ApiModelProperty("是否已被红冲")
    @TableField("is_redReverse")
    private Boolean isRedReverse = Boolean.FALSE;

    @ApiModelProperty("是否是异常单据")
    @TableField("is_abnormal")
    private Boolean isAbnormal = Boolean.FALSE;


}
