package com.huake.erp.fms.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author huixiao.song
 * @date 2024-09-24
 * @desc 金额统计数据对象
 */
@Data
@ApiModel("金额统计数据对象")
public class AmountStatisticsRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4156171929895815968L;

    @ApiModelProperty("到账总金额")
    private BigDecimal receivedAmount;

    @ApiModelProperty("到账总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receivedAmountYoY;

    @ApiModelProperty("到账总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal receivedAmountMoM;

    @ApiModelProperty("结汇总金额")
    private BigDecimal arrivalAmount;

    @ApiModelProperty("结汇总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal arrivalAmountYoY;

    @ApiModelProperty("结汇总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal arrivalAmountMoM;

    @ApiModelProperty("实收总金额")
    private BigDecimal realIncomeAmount;

    @ApiModelProperty("实收总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal realIncomeAmountYoY;

    @ApiModelProperty("实收总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal realIncomeAmountMoM;

    @ApiModelProperty("出口总金额")
    private BigDecimal exportAmount;

    @ApiModelProperty("出口总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal exportAmountYoY;

    @ApiModelProperty("出口总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal exportAmountMoM;

    @ApiModelProperty("内销总金额")
    private BigDecimal domesticAmount;

    @ApiModelProperty("内销总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal domesticAmountYoY;

    @ApiModelProperty("内销总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal domesticAmountMoM;

    @ApiModelProperty("跨境订单总额")
    private BigDecimal crossBorderOrderAmount;

    @ApiModelProperty("跨境订单总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal crossBorderOrderAmountYoY;

    @ApiModelProperty("跨境订单总额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal crossBorderOrderAmountMoM;

    @ApiModelProperty("在线订单总额")
    private BigDecimal onlineOrderAmount;

    @ApiModelProperty("在线订单总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal onlineOrderAmountYoY;

    @ApiModelProperty("在线订单总额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal onlineOrderAmountMoM;

    @ApiModelProperty("收汇手续费总金额")
    private BigDecimal foreignExchangeCollectionFeeAmount;

    @ApiModelProperty("收汇手续费总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal foreignExchangeCollectionFeeAmountYoY;

    @ApiModelProperty("收汇手续费总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal foreignExchangeCollectionFeeAmountMoM;

    @ApiModelProperty("结汇手续费总金额")
    private BigDecimal foreignExchangeSettlementFeeAmount;

    @ApiModelProperty("结汇手续费总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal foreignExchangeSettlementFeeAmountYoY;

    @ApiModelProperty("结汇手续费总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal foreignExchangeSettlementFeeAmountMoM;

    @ApiModelProperty("手续费总金额")
    private BigDecimal troubleChargeAmount;

    @ApiModelProperty("手续费总金额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal troubleChargeAmountYoY;

    @ApiModelProperty("手续费总金额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal troubleChargeAmountMoM;

}
