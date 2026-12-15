package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 外汇到账单实体类
 *
 * @author heyangyang
 * @since 2024-07-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_collection_claim")
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "FmsForeignExchangeToBill", description = "收款单、外汇到账单、认领单基础信息表-实体类")
public class FmsForeignExchangeToBill extends FmsCollectionClaim {

    @Serial
    private static final long serialVersionUID = -23980420156777417L;
    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long orderId;

    /**
     * 单据类型：34 收款认领单 35 外汇到账单 36 收款单
     */
    @ApiModelProperty(value = "单据类型：34 收款认领单 35 外汇到账单 36 收款单")
    @TableField("order_type")
    private Integer orderType;

    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    /**
     * 单据状态 0未完成1未认领2已认领3已完成
     */
    @ApiModelProperty("BizOrderStatusEnum 状态")
    private Integer orderStatus;

    /**
     * 订单冻结状态 0未冻结1已冻结
     */
    @ApiModelProperty("订单冻结状态 0未冻结1已冻结")
    private Boolean orderFreezeStatus;

    /**
     * 水单附件
     */
    @ApiModelProperty("水单附件")
    private Long bankReceipt;
    /**
     * 水单附件文件对象
     */
    @ApiModelProperty("水单附件文件对象")
    @TableField(exist = false)
    private SysFile bankReceiptFileVo;
    /**
     * 到账日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("到账日期")
    private Date receiveDate;
    /**
     * 到账金额
     */
    @ApiModelProperty("到账金额")
    private BigDecimal arrivalAmount;
    /**
     * 到账币别
     */
    @ApiModelProperty("到账币别")
    private Long currencyId;
    /**
     * 到账币别名称
     */
    @ApiModelProperty("到账币别名称")
    private String currencyName;
    /**
     * 收款账户id
     */
    @ApiModelProperty("收款账户id")
    private Long receiptAccountId;
    /**
     * 收款账户
     */
    @ApiModelProperty("收款账户")
    private String accountName;
    /**
     * 收款名称
     */
    @ApiModelProperty("收款名称")
    private String receiptName;
    /**
     * 收款账号
     */
    @ApiModelProperty("收款账号")
    private String receiptAccountNo;
    /**
     * 银行名称
     */
    @ApiModelProperty("银行名称")
    private String bankName;
    /**
     * 付款国家id
     */
    @ApiModelProperty("付款国家id")
    private Long paymentCountry;
    /**
     * 付款国家名称
     */
    @ApiModelProperty("付款国家名称")
    private String paymentCountryName;
    /**
     * 付款账号id
     */
    @ApiModelProperty("付款账户id")
    private Long paymentAccountId;
    /**
     * 付款名称
     */
    @ApiModelProperty("付款名称")
    private String paymentName;
    /**
     * 付款账号
     */
    @ApiModelProperty("付款账号")
    private String paymentAccount;
    /**
     * 付款银行
     */
    @ApiModelProperty("付款银行")
    private String paymentBank;
    /**
     * 付款备注
     */
    @ApiModelProperty("付款备注")
    private String paymentRemarks;
    /**
     * 到账人民币金额等于到账金额*当日汇率
     */
    @ApiModelProperty("到账人民币金额等于到账金额*当日汇率")
    @TableField(value = "received_amount_rmb")
    private BigDecimal receivedAmountCNY;
    /**
     * 结汇总金额
     */
    @ApiModelProperty("结汇总金额")
    @TableField("exchange_settlement_amount_sum")
    private BigDecimal exchangeSettlementAmountSum = BigDecimal.ZERO;
    /**
     * 关联订单总数
     */
    @ApiModelProperty("关联订单总数")
    @TableField("order_count")
    private Integer orderCount = NumberConstants.ZERO;
    /**
     * 认领总数
     */
    @ApiModelProperty("认领总数")
    @TableField("claim_count")
    private Integer claimCount = NumberConstants.ZERO;

    /**
     * 结算账户id
     */
    @ApiModelProperty(value = "结算账户id")
    @TableField("settlement_account_id")
    private Long settlementAccountId;

    /**
     * 结算账户名称
     */
    @ApiModelProperty(value = "结算账户名称")
    @TableField("settlement_account_name")
    private String settlementAccountName;

    /**
     * 结算账户
     */
    @ApiModelProperty(value = "结算账户")
    @TableField("settlement_account")
    private String settlementAccount;

    /**
     * 结算账户银行名称
     */
    @ApiModelProperty(value = "结算账户银行名称")
    @TableField("settlement_account_bank")
    private String settlementAccountBank;

    /**
     * 结算账户银行账号
     */
    @ApiModelProperty(value = "结算账户银行账号")
    @TableField("settlement_account_bank_account")
    private String settlementAccountBankAccount;

    /**
     * 原币兑当前组织本位币的汇率。
     */
    @ApiModelProperty("原币兑本位币汇率")
    @BigDecimalCustomize(scale = 10)
    private BigDecimal currentRate;
    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 是否公告
     */
    @ApiModelProperty("是否公告")
    private Boolean isPublish;

    @ApiModelProperty("是否异常单据")
    private Boolean isAbnormal;

    /**
     * 收汇金额
     */
    @ApiModelProperty(value = "收汇金额")
    @TableField("remittance_amount")
    private BigDecimal remittanceAmount;

    /**
     * 结汇手续费
     */
    @ApiModelProperty(value = "结汇手续费")
    @TableField("foreign_exchange_settlement_fee")
    private BigDecimal foreignExchangeSettlementFee;

    /**
     * 实收金额
     */
    @ApiModelProperty(value = "实收金额")
    @TableField("real_income_amount")
    private BigDecimal realIncomeAmount;

    /**
     * 分摊批次号(规则年月日时分秒)
     */
    @ApiModelProperty(value = "分摊批次号(规则年月日时分秒)")
    @TableField("allocation_batch_number")
    private String allocationBatchNumber;

    /**
     * 是否可以提交
     */
    @ApiModelProperty(value = "是否可以提交")
    @TableField("submit")
    private Integer submit;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    @TableField("source_bill_id")
    private Long sourceBillId;

    /**
     * 源单类型
     */
    @ApiModelProperty(value = "源单类型")
    @TableField("source_bill_type")
    private Integer sourceBillType;

    /**
     * 手续费
     */
    @ApiModelProperty(value = "手续费")
    @TableField("trouble_charge")
    private BigDecimal troubleCharge;

}
