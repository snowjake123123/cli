package com.huake.erp.business.vo.resp.trace;


import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.system.entity.SysFile;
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
 * 销售订单入库跟踪vo
 *
 * @author jiangzc
 * @since 2025-03-07
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizCollectionRecordTraceVo", description = "销售订单收款跟踪VO")
public class BizCollectionRecordTraceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -172613865008749916L;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("订单总额币别名称")
    private String orderAmountCurrencyName;

    @ApiModelProperty(value = "未收款金额")
    private BigDecimal unReceiptAmount;

    @ApiModelProperty("未收款金额币别名称")
    private String unReceiptAmountCurrencyName;

    @ApiModelProperty("收汇金额")
    private BigDecimal remittanceAmount = BigDecimal.ZERO;

    @ApiModelProperty("收汇金额币别名称")
    private String remittanceAmountCurrencyName;

    @ApiModelProperty(value = "收汇手续费")
    private BigDecimal foreignExchangeCollectionFee = BigDecimal.ZERO;

    @ApiModelProperty("收汇手续费币别名称")
    private String foreignExchangeCollectionFeeCurrencyName;

    @ApiModelProperty("结汇金额")
    private BigDecimal exchangeSettlementAmount = BigDecimal.ZERO;

    @ApiModelProperty("结汇金额币别名称")
    private String exchangeSettlementAmountCurrencyName;

    @ApiModelProperty("结汇手续费")
    private BigDecimal foreignExchangeSettlementFee = BigDecimal.ZERO;

    @ApiModelProperty("结汇手续费币别名称")
    private String foreignExchangeSettlementFeeCurrencyName;

    @ApiModelProperty("汇兑损益")
    private BigDecimal exchangeGainOrLoss = BigDecimal.ZERO;

    @ApiModelProperty("汇兑损益币别名称")
    private String exchangeGainOrLossCurrencyName;

    @ApiModelProperty(value = "实收金额")
    private BigDecimal receiptAmount = BigDecimal.ZERO;

    @ApiModelProperty("实收金额币别名称")
    private String receiptAmountCurrencyName;

    @ApiModelProperty(value = "收款认领单列表")
    private List<CollectionClaimTraceVo> collectionClaimList;

    @ApiModelProperty(value = "外汇到帐单列表")
    private List<ForeignExchangeToBillTraceVo> foreignExchangeToBillList;

    @ApiModelProperty(value = "付款单列表")
    private List<CollectionTraceVo> collectionList;


    @Setter
    @Getter
    public static class CollectionClaimTraceVo implements Serializable {

        @Serial
        private static final long serialVersionUID = -2738090882070521657L;
        @ApiModelProperty("主键")
        private Long orderId;

        @ApiModelProperty("单据编号")
        private String orderCode;

        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderDate;

        @ApiModelProperty("单据状态 1未完成2待认领3已认领4已完成")
        private Integer orderStatus;

        @ApiModelProperty("水单附件")
        private Long bankReceipt;

        @ApiModelProperty("水单附件文件对象")
        @TableField(exist = false)
        private SysFile bankReceiptFileVo;

        @ApiModelProperty("创建人名称")
        private String createName;

        @ApiModelProperty("收款账户")
        private String accountName;

        @ApiModelProperty(value = "是否红单")
        private Boolean isRedBill;

        @ApiModelProperty("收汇手续费")
        private BigDecimal foreignExchangeCollectionFee;

        @ApiModelProperty("收汇手续费币别名称")
        private String foreignExchangeCollectionFeeCurrencyName;

        @ApiModelProperty("收汇金额")
        private BigDecimal remittanceAmount;

        @ApiModelProperty("收汇金额币别名称")
        private String remittanceAmountCurrencyName;

        @ApiModelProperty("币别名称")
        private String currencyName;

        @ApiModelProperty("结汇手续费")
        private BigDecimal foreignExchangeSettlementFee;

        @ApiModelProperty("结汇手续费币别名称")
        private String foreignExchangeSettlementFeeCurrencyName;

        @ApiModelProperty("结汇金额")
        private BigDecimal exchangeSettlementAmount;

        @ApiModelProperty("结汇金额币别名称")
        private String exchangeSettlementAmountCurrencyName;

        @ApiModelProperty("结汇损益")
        private BigDecimal exchangeGainOrLoss;

        @ApiModelProperty("结汇损益币别名称")
        private String exchangeGainOrLossCurrencyName;

        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;

        @ApiModelProperty("实收金额币别名称")
        private String realIncomeAmountCurrencyName;

        @ApiModelProperty("本位币别名称")
        private String standardCurrencyName;

        @ApiModelProperty("认领人姓名")
        private String claimantName;
    }

    @Setter
    @Getter
    public static class ForeignExchangeToBillTraceVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 4128090371446410656L;
        @ApiModelProperty("主键")
        private Long orderId;

        @ApiModelProperty("单据编号")
        private String orderCode;

        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderDate;

        @ApiModelProperty("BizOrderStatusEnum 状态")
        private Integer orderStatus;

        @ApiModelProperty("创建人名称")
        private String createName;

        @ApiModelProperty(value = "是否红单")
        private Boolean isRedBill;

        @ApiModelProperty("结汇手续费")
        private BigDecimal foreignExchangeSettlementFee;

        @ApiModelProperty("结汇手续费币别名称")
        private String foreignExchangeSettlementFeeCurrencyName;

        @ApiModelProperty("结汇金额")
        private BigDecimal exchangeSettlementAmount;

        @ApiModelProperty("结汇金额币别名称")
        private String exchangeSettlementAmountCurrencyName;

        @ApiModelProperty("结汇损益")
        private BigDecimal exchangeGainOrLoss;

        @ApiModelProperty("结汇损益币别名称")
        private String exchangeGainOrLossCurrencyName;

        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;

        @ApiModelProperty("实收金额币别名称")
        private String realIncomeAmountCurrencyName;

        @ApiModelProperty("对应收款认领单id")
        private Long collectionClaimId;
    }

    @Setter
    @Getter
    public static class CollectionTraceVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 6181611674388097922L;
        @ApiModelProperty("主键")
        private Long orderId;

        @ApiModelProperty("单据编号")
        private String orderCode;

        @ApiModelProperty("单据编号")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderDate;

        @ApiModelProperty("BizOrderStatusEnum 状态")
        private Integer orderStatus;

        @ApiModelProperty("创建人名称")
        private String createName;

        @ApiModelProperty("收款账户")
        private String accountName;

        @ApiModelProperty("到账日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date receiveDate;

        @ApiModelProperty(value = "是否红单")
        private Boolean isRedBill;

        /**
         * 收款认领单与销售订单的逆向关联标记，仅用于阶段状态计算。
         */
        @JsonIgnore
        @ApiModelProperty(hidden = true)
        private Integer isCancel;

        @ApiModelProperty("手续费")
        private BigDecimal troubleCharge;

        @ApiModelProperty("手续费币别名称")
        private String troubleChargeCurrencyName;

        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;

        @ApiModelProperty("实收金额币别名称")
        private String realIncomeAmountCurrencyName;

        @ApiModelProperty("本位币别名称")
        private String standardCurrencyName;
    }
}

