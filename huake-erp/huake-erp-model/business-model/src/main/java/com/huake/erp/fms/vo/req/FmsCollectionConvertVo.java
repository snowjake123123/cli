package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 收款单自动转换数据
 *
 * @author heyangyang
 * @since 2023-06-08
 */

@Getter
@Setter
@ToString
@ApiModel("收款单自动转换数据（update）")
public class FmsCollectionConvertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7166225816971282679L;

    /**
     * 基础信息
     */
    @ApiModelProperty("基础信息")
    private FmsReceivedClaim claim;

    /**
     * 关联订单信息
     */
    @ApiModelProperty("关联订单信息")
    private List<FmsReceivedClaimRelate> relates;


    /**
     * 基础信息
     *
     * @author heyangyang
     * @since 2023-06-08
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("基础信息（update）")
    public static class FmsReceivedClaim implements Serializable {

        @Serial
        private static final long serialVersionUID = 3829934385903916947L;

        /**
         * 单据状态 0未完成1未认领2已认领3已完成 传参时无需传此值
         */
        @ApiModelProperty("单据状态 1未完成2待认领3已认领4已完成  传参时无需传此值")
        private Integer orderStatus;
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
        private String paymentAccountId;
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
         * 收汇金额
         */
        @ApiModelProperty(value = "收汇金额")
        private BigDecimal remittanceAmount;
        /**
         * 实收金额
         */
        @ApiModelProperty(value = "实收金额")
        private BigDecimal realIncomeAmount;

        /**
         * 源单id
         */
        @ApiModelProperty(value = "源单id")
        private Long sourceBillId;

        /**
         * 手续费
         */
        @ApiModelProperty("手续费")
        private BigDecimal troubleCharge;

        /**
         * 到账人民币金额等于到账金额*当日汇率
         */
        @ApiModelProperty("到账人民币金额等于到账金额*当日汇率")
        private BigDecimal receivedAmountCNY;
        /**
         * 已落位的结汇本位币合计，生成时直接传递。
         */
        @ApiModelProperty("结汇本位币合计")
        private BigDecimal exchangeSettlementAmountSum;

        @ApiModelProperty(value = "提交人")
        private Long submitBy;

        @ApiModelProperty(value = "提交人名称")
        private String submitName;
        @ApiModelProperty("当日汇率")
        private BigDecimal currentRate;
        @ApiModelProperty("是否异常单据")
        private Boolean isAbnormal;
    }

    /**
     * 基础信息
     *
     * @author heyangyang
     * @since 2023-06-08
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("关联订单信息（update）")
    public static class FmsReceivedClaimRelate implements Serializable {

        @Serial
        private static final long serialVersionUID = 6162781611601366972L;

        /**
         * 关联订单id
         */
        @ApiModelProperty("关联订单id")
        private Long relatedOrderId;
        /**
         * 关联订单类型
         */
        @ApiModelProperty("关联订单类型 12内销13出口135跨境订单136在线订单")
        private Integer sourceOrderType;
        /**
         * 关联订单日期
         */
        @ApiModelProperty("关联订单日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date sourceOrderDate;

        @ApiModelProperty("关联订单编号")
        private String sourceOrderCode;
        /**
         * 源制单人id
         */
        @ApiModelProperty("源制单人id")
        private Long sourceOrderCreateBy;
        /**
         * 源制单人名称
         */
        @ApiModelProperty("源制单人名称")
        private String sourceOrderCreateName;
        /**
         * 订单金额
         */
        @ApiModelProperty("订单金额")
        private BigDecimal orderAmount;
        /**
         * 收汇手续费
         */
        @ApiModelProperty("收汇手续费")
        private BigDecimal foreignExchangeCollectionFee;
        /**
         * 收汇金额
         */
        @ApiModelProperty("收汇金额")
        private BigDecimal remittanceAmount;
        /**
         * 源单已落位的结汇本位币金额，生成和红冲不得丢失或再次换算。
         */
        @ApiModelProperty("结汇本位币金额")
        private BigDecimal exchangeSettlementAmount;
        /**
         * 源单已落位的汇兑损益，单位为组织本位币。
         */
        @ApiModelProperty("汇兑损益，本位币")
        private BigDecimal exchangeGainOrLoss;
        /**
         * 结汇手续费原币金额。
         */
        @ApiModelProperty("结汇手续费原币金额")
        private BigDecimal foreignExchangeSettlementFee;
        /**
         * 银行结汇汇率，保持原币兑CNY快照。
         */
        @ApiModelProperty("银行结汇汇率，原币兑CNY")
        private BigDecimal exchangeSettlementRate;


        /**
         * 是否作废
         */
        @ApiModelProperty("是否作废")
        private Integer isCancel;

        /**
         * 币别id
         */
        @ApiModelProperty("币别id")
        private Long currencyId;
        /**
         * 币别名称
         */
        @ApiModelProperty("币别名称")
        private String currencyName;
        /**
         * 手续费
         */
        @ApiModelProperty("手续费")
        private BigDecimal troubleCharge;
        /**
         * 实收金额
         */
        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;
        /**
         * 本位币别id
         */
        @ApiModelProperty("本位币别id")
        private Long standardCurrencyId;
        /**
         * 本位币别
         */
        @ApiModelProperty("本位币别名称")
        private String standardCurrencyName;
        /**
         * 备注
         */
        @ApiModelProperty("备注")
        private String remarks;
        /**
         * 当前汇率
         */
        @ApiModelProperty("当前汇率")
        @BigDecimalCustomize(scale = 4)
        private BigDecimal currentRate;
        /**
         * 租户id
         */
        @ApiModelProperty("租户id")
        private Long tenantId;
    }
}
