package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 外汇到账单编辑
 *
 * @author heyangyang
 * @since 2023-06-02
 */
@Getter
@Setter
@ToString
@ApiModel("外汇到账单编辑")
public class FmsForeignExchangeToBillEditReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3396573341682421366L;
    /**
     * 外汇到账单基本信息
     */
    @NotNull(message = "{NotNull.FmsForeignExchangeToBillEditReqVo.claim}")
    @ApiModelProperty("外汇到账单基本信息")
    @Valid
    private Claim claim;

    /**
     * 外汇到账单关联订单信息
     */
    @ApiModelProperty("外汇到账单关联订单信息")
    @NotNull(message = "{NotNull.FmsForeignExchangeToBillEditReqVo.relates}")
    @Size(min = 1, message = "{Size.FmsForeignExchangeToBillEditReqVo.relates}")
    @Valid
    private List<Relate> relates;

    /**
     * 外汇到账单基本信息编辑
     *
     * @author heyangyang
     * @since 2023-06-02
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("外汇到账单基本信息编辑")
    public static class Claim implements Serializable {

        @Serial
        private static final long serialVersionUID = -598738643934097476L;

        /**
         * 主键
         */
        @NotNull(message = "{NotNull.Claim.orderId}")
        @ApiModelProperty(value = "主键")
        private Long orderId;
        /**
         * 结算账户id
         */
        @ApiModelProperty(value = "结算账户id")
        private Long settlementAccountId;

        /**
         * 结算账户名称
         */
        @ApiModelProperty(value = "结算账户名称")
        private String settlementAccountName;

        /**
         * 结算账户
         */
        @ApiModelProperty(value = "结算账户")
        private String settlementAccount;

        /**
         * 结算账户银行名称
         */
        @ApiModelProperty(value = "结算账户银行名称")
        private String settlementAccountBank;

        /**
         * 收汇金额
         */
        @ApiModelProperty(value = "收汇金额")
        @TableField("remittance_amount")
        private BigDecimal remittanceAmount;

        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;
        /**
         * 结算账户银行账号
         */
        @ApiModelProperty(value = "结算账户银行账号")
        private String settlementAccountBankAccount;

        /**
         * 付款备注
         */
        @ApiModelProperty("付款备注")
        private String paymentRemarks;

        /**
         * 当前汇率
         */
        @ApiModelProperty("当前汇率")
        private BigDecimal currentRate;

        @ApiModelProperty(value = "结汇手续费")
        private BigDecimal foreignExchangeSettlementFee;
        @ApiModelProperty("是否异常单据")
        private Boolean isAbnormal;
    }

    /**
     * 外汇到账单关联订单编辑
     *
     * @author heyangyang
     * @since 2023-06-02
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("外汇到账单关联订单信息编辑")
    public static class Relate implements Serializable {

        @Serial
        private static final long serialVersionUID = -5691981950745398078L;

        @ApiModelProperty(value = "主键")
        private Long id;

        @ApiModelProperty("收汇手续费")
        private BigDecimal foreignExchangeSettlementFee;

        @ApiModelProperty("结汇汇率")
        @BigDecimalCustomize(scale = 4)
        private BigDecimal exchangeSettlementRate;

        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;

        @ApiModelProperty("币别id")
        private Long currencyId;

        @ApiModelProperty("币别名称")
        private String currencyName;

        @ApiModelProperty("当前汇率")
        private BigDecimal currentRate;

        @ApiModelProperty("汇兑损益")
        private BigDecimal exchangeGainOrLoss;

        @ApiModelProperty("手续费")
        private BigDecimal troubleCharge;

        @ApiModelProperty("结汇金额")
        private BigDecimal exchangeSettlementAmount;
    }

}
