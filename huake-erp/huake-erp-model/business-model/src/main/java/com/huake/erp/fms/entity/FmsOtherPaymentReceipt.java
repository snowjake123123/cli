package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 其他收付款单
 *
 * @author heyangyang
 * @since 2023-07-19
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fms_other_payment_receipt")
@ApiModel(value = "FmsOtherPaymentReceipt对象", description = "其他收付款单")
public class FmsOtherPaymentReceipt extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.id}")
    private Long id;

    /**
     * 单据类型 56 其他收款单 57 其他付款单
     */
    @ApiModelProperty(value = "单据类型 56 其他收款单 57 其他付款单")
    @TableField("bill_type")
    @NotNull(message = "{NotNull.FmsOtherPaymentReceipt.billType}")
    @Range(min = 56, max = 57, message = "{Range.FmsOtherPaymentReceipt.billType}")
    private Integer billType;

    @TableField("instance_id")
    @ApiModelProperty("流程id")
    private Long instanceId;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;
    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @TableField("code")
    private String code;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @TableField("document_date")
    @NotNull(message = "{NotNull.FmsOtherPaymentReceipt.documentDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 单据状态: 1 未完成 3 已完成
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 3 已完成")
    @TableField("document_status")
    private Integer documentStatus;

    /**
     * 收支项目id
     */
    @ApiModelProperty(value = "收支项目id")
    @TableField("income_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.incomeId}")
    private Long incomeId;

    /**
     * 收支项目名称
     */
    @ApiModelProperty(value = "收支项目名称")
    @TableField("income_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.incomeName}")
    private String incomeName;

    /**
     * 所属部门id
     */
    @ApiModelProperty(value = "所属部门id")
    @TableField("dept_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.deptId}")
    private Long deptId;

    /**
     * 所属部门名称
     */
    @ApiModelProperty(value = "所属部门名称")
    @TableField("dept_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.deptName}")
    private String deptName;

    /**
     * 负责人id
     */
    @ApiModelProperty(value = "负责人id")
    @TableField("head_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.headId}")
    private Long headId;

    /**
     * 负责人名称
     */
    @ApiModelProperty(value = "负责人名称")
    @TableField("head_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.headName}")
    private String headName;

    /**
     * 收/付款金额
     */
    @ApiModelProperty(value = "收/付款金额")
    @TableField("amount")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.amount}")
    @Range(max = 10000000000L, message = "{Range.FmsOtherPaymentReceipt.amount}")
    private BigDecimal amount;

    /**
     * 本位币收/付款金额
     */
    @ApiModelProperty(value = "本位币收/付款金额")
    @TableField("base_currency_amount")
    private BigDecimal baseCurrencyAmount;

    /**
     * 币别Id
     */
    @ApiModelProperty(value = "币别Id")
    @TableField("currency_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.currencyId}")
    private Long currencyId;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    @TableField("currency_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.currencyName}")
    private String currencyName;

    /**
     * 账户
     */
    @ApiModelProperty(value = "账户")
    @TableField("account")
    @Size(max = 32, message = "{Size.FmsOtherPaymentReceipt.account}")
    private String account;

    /**
     * 账号
     */
    @ApiModelProperty(value = "账号")
    @TableField("account_number")
    @Size(max = 32, message = "{Size.FmsOtherPaymentReceipt.accountNumber}")
    private String accountNumber;

    /**
     * 开户行
     */
    @ApiModelProperty(value = "开户行")
    @TableField("bank_of_deposit")
    @Size(max = 64, message = "{Size.FmsOtherPaymentReceipt.bankOfDeposit}")
    private String bankOfDeposit;

    /**
     * 结算方式id
     */
    @ApiModelProperty(value = "结算方式id")
    @TableField("settlement_method_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.settlementMethodId}")
    private Long settlementMethodId;

    /**
     * 结算方式
     */
    @ApiModelProperty(value = "结算方式")
    @TableField("settlement_method_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.settlementMethodName}")
    private String settlementMethodName;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;
    /**
     * 基础账户id
     */
    @ApiModelProperty(value = "基础账户id")
    @TableField("basic_account_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.FmsOtherPaymentReceipt.basicAccountId}")
    private Long basicAccountId;

    /**
     * 基础账户
     */
    @ApiModelProperty(value = "基础账户")
    @TableField("basic_account_")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.basicAccount}")
    private String basicAccount;

    /**
     * 基础账户名称
     */
    @ApiModelProperty(value = "基础账户名称")
    @TableField("basic_account_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.basicAccountName}")
    private String basicAccountName;

    /**
     * 基础账号
     */
    @ApiModelProperty(value = "基础账号")
    @TableField("basic_account_number")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "{NotBlank.FmsOtherPaymentReceipt.basicAccountNumber}")
    private String basicAccountNumber;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @TableField("remark")
    @Size(max = 100, message = "{Size.FmsOtherPaymentReceipt.remark}")
    private String remark;

    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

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

    /**
     * 付款日期
     */
    @ApiModelProperty("付款日期")
    @TableField("payment_date")
    @NotNull(message = "{NotNull.FmsOtherPaymentReceipt.paymentDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentDate;
}
