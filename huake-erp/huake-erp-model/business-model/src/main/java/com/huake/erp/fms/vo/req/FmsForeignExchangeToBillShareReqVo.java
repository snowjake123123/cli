package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 外汇到账单分摊参数
 *
 * @author heyangyang
 * @since 2023-06-03
 */
@Getter
@Setter
@ToString
@ApiModel("外汇到账单分摊参数")
public class FmsForeignExchangeToBillShareReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8903918102134792036L;

    /**
     * 所选订单id集合
     */
    @NotNull(message = "{NotNull.FmsForeignExchangeToBillShareReqVo.orderIds}")
    @Size(min = 1, message = "{Size.FmsForeignExchangeToBillShareReqVo.orderIds}")
    @ApiModelProperty(value = "所选订单id集合")
    private List<Long> orderIds;

    /**
     * 分摊批次号(规则年月日时分秒)
     */
    @NotBlank(message = "{NotBlank.FmsForeignExchangeToBillShareReqVo.allocationBatchNumber}")
    @ApiModelProperty(value = "分摊批次号(规则年月日时分秒)")
    private String allocationBatchNumber;

    /**
     * 分摊手续分
     */
    @NotNull(message = "{NotNull.FmsForeignExchangeToBillShareReqVo.allocationHandlingFee}")
    @ApiModelProperty(value = "分摊手续费")
    private BigDecimal allocationHandlingFee;

    /**
     * 实收金额
     */
    @ApiModelProperty(value = "实收金额")
    private BigDecimal realIncomeAmount;

    /**
     * 结汇汇率
     */
    @ApiModelProperty("结汇汇率")
    @BigDecimalCustomize(scale = 4)
    private BigDecimal exchangeSettlementRate;

    /**
     * 结算账户ID。
     */
    @NotNull(message = "{NotNull.FmsForeignExchangeToBillShareReqVo.settlementAccountId}")
    @ApiModelProperty("结算账户id")
    private Long settlementAccountId;

    /**
     * 结算账户名称。
     */
    @ApiModelProperty("结算账户名称")
    private String settlementAccountName;

    /**
     * 结算账户标签。
     */
    @ApiModelProperty("结算账户")
    private String settlementAccount;

    /**
     * 结算账户银行名称。
     */
    @ApiModelProperty("结算账户银行名称")
    private String settlementAccountBank;

    /**
     * 结算账户银行账号。
     */
    @ApiModelProperty("结算账户银行账号")
    private String settlementAccountBankAccount;

}
