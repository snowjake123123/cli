package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.DownListTypeVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 外汇到账单返回数据
 *
 * @author heyangyang
 * @since 2023-06-02
 */
@Getter
@Setter
@ApiModel(value = "FmsForeignExchangeToBillPageRespVo", description = "外汇到账单返回数据")
public class FmsForeignExchangeToBillPageRespVo implements Serializable {

    /**
     * 主键
     */
    @ApiModelProperty("主键")
    private Long orderId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long createBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String createName;
    /**
     * 到账日期
     */
    @ApiModelProperty("到账日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    /**
     * 到账金额
     */
    @ApiModelProperty("到账金额")
    private BigDecimal arrivalAmount;

    /**
     * 结汇手续费
     */
    @ApiModelProperty(value = "结汇手续费")
    private BigDecimal foreignExchangeSettlementFee;

    /**
     * 到账币别名称
     */
    @ApiModelProperty("到账币别名称")
    private String currencyName;

    /**
     * 到账人民币金额等于到账金额*当日汇率
     */
    @ApiModelProperty("到账人民币金额等于到账金额*当日汇率")
    private BigDecimal receivedAmountCNY;

    /**
     * 收款账户
     */
    @ApiModelProperty("收款账户")
    private String accountName;

    /**
     * 分摊结算账户 ID。
     */
    @ApiModelProperty("结算账户id")
    private Long settlementAccountId;

    /**
     * 分摊结算账户名称。
     */
    @ApiModelProperty("结算账户名称")
    private String settlementAccountName;

    /**
     * 分摊结算账户标签。
     */
    @ApiModelProperty("结算账户")
    private String settlementAccount;

    /**
     * 分摊结算账户银行名称。
     */
    @ApiModelProperty("结算账户银行名称")
    private String settlementAccountBank;

    /**
     * 分摊结算账户银行账号。
     */
    @ApiModelProperty("结算账户银行账号")
    private String settlementAccountBankAccount;

    /**
     * 付款国家名称
     */
    @ApiModelProperty("付款国家名称")
    private String paymentCountryName;

    /**
     * 认领人姓名
     */
    @ApiModelProperty("认领人姓名")
    private String claimantNames;

    /**
     * 实收金额
     */
    @ApiModelProperty(value = "实收金额")
    private BigDecimal realIncomeAmount;

    /**
     * 本位币别
     */
    @ApiModelProperty("本位币别名称")
    private String standardCurrencyName;

    /**
     * 分摊批次号(规则年月日时分秒)
     */
    @ApiModelProperty(value = "分摊批次号(规则年月日时分秒)")
    private String allocationBatchNumber;

    /**
     * 收汇金额
     */
    @ApiModelProperty(value = "收汇金额")
    private BigDecimal remittanceAmount;

    /**
     * 关联订单数量
     */
    @ApiModelProperty(value = "关联订单数量")
    private Integer numberOfRelatedOrder;

    @ApiModelProperty("关联单据")
    private List<DownListTypeVo> sourceOrderCode;
    
    @ApiModelProperty("是否异常单据")
    private Boolean isAbnormal = Boolean.FALSE;

}
