package com.huake.erp.business.vo.resp.report;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-30
 */

@Getter
@Setter
@ToString
@ApiModel("销售订单利润报表统计列表反参")
public class BizSaleProfitStatisticPageResp {

    @ApiModelProperty(value = "销售订单号")
    private Long saleOrderId;

    @ApiModelProperty(value = "销售订单号")
    private String saleOrderCode;

    @ApiModelProperty(value = "销售订单币别")
    private String saleCurrencyName;

    @ApiModelProperty(value = "订单类型")
    private Integer orderType;

    /**
     * 销售订单已记账的原币兑当前本位币比率，保留七位精度。
     */
    @ApiModelProperty(value = "销售订单原币兑本位币汇率")
    @BigDecimalCustomize(scale = 7)
    private BigDecimal saleExchangeRate;

    @ApiModelProperty(value = "产品金额")
    private BigDecimal productAmount;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal feeAmount;

    @ApiModelProperty(value = "销售额")
    private BigDecimal salesVolume;

    @ApiModelProperty(value = "所属部门")
    private String department;

    @ApiModelProperty(value = "销售制单人")
    private String salesCreatorName;

    @ApiModelProperty("出运状态  0 未出运 1 部分出运  2 已出运")
    private Integer shipmentStatus;

    @ApiModelProperty("收款状态  0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    @ApiModelProperty("付款状态  0 未付款 1 部分付款 2 已付款")
    private Integer paymentStatus;

    @ApiModelProperty(value = "供货订单号")
    private List<SupplyOrderInfo> supplyOrderInfoList;

    @ApiModelProperty(value = "初级毛利润")
    private BigDecimal primaryGrossProfit;

    @ApiModelProperty(value = "利润占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal profitRatio;

    @ApiModelProperty(value = "运输费用")
    private BigDecimal transportCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "售后费用")
    private BigDecimal afterSalesCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "其他费用：销售订单关联的付款申请单（已完成）申请金额之和 + 关联的费用报销单（已完成）报销金额之和")
    private BigDecimal otherCost = BigDecimal.ZERO;

    @ApiModelProperty(value = "银行手续费")
    private BigDecimal bankHandlingFee = BigDecimal.ZERO;

    @ApiModelProperty(value = "毛利润")
    private BigDecimal grossProfit;

    @ApiModelProperty(value = "毛利占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossProfitRatio;

    @ApiModelProperty(value = "实收总额")
    private BigDecimal actualReceiptTotal = BigDecimal.ZERO;


    @Getter
    @Setter
    public static class SupplyOrderInfo {
        @ApiModelProperty(value = "供货订单号")
        private List<SupplyOrderIdAndCode> supplyOrderBaseInfos;

        @ApiModelProperty(value = "供货金额")
        private BigDecimal supplyAmount;

        @ApiModelProperty(value = "单据类型")
        private String documentType;

    }

    @Getter
    @Setter
    @EqualsAndHashCode(of = {"supplyOrderId", "supplyOrderCode"})
    public static class SupplyOrderIdAndCode {
        @ApiModelProperty(value = "供货订单号")
        private Long supplyOrderId;

        @ApiModelProperty(value = "供货订单号")
        private String supplyOrderCode;

        @ApiModelProperty(value = "供货订单类型")
        private Integer supplyOrderType;

        @ApiModelProperty(value = "供货制单人")
        private String supplyCreator;

    }
}
