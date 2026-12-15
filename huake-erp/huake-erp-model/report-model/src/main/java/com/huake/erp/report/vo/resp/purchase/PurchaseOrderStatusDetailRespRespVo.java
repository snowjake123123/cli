package com.huake.erp.report.vo.resp.purchase;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 采购订单执行分析报表数据响应实体类(订单状态)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表数据响应实体类(订单状态)")
public class PurchaseOrderStatusDetailRespRespVo extends PurchaseExecutionDetailBaseRespVo {

    @Serial
    private static final long serialVersionUID = 272345513920518270L;

    @ApiModelProperty("未完成金额")
    private BigDecimal unCompletedAmount;

    @ApiModelProperty("未完成金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unCompletedAmountPercent;

    @ApiModelProperty("未完成单据数量")
    private Integer unCompletedNum;

    @ApiModelProperty("未完成单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unCompletedNumPercent;

    @ApiModelProperty("执行中金额")
    private BigDecimal executeAmount;

    @ApiModelProperty("执行中金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal executeAmountPercent;

    @ApiModelProperty("执行中单据数量")
    private Integer executeNum;

    @ApiModelProperty("执行中单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal executeNumPercent;

    @ApiModelProperty("已完成金额")
    private BigDecimal completedAmount;

    @ApiModelProperty("已完成金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal completedAmountPercent;

    @ApiModelProperty("已完成单据数量")
    private Integer completedNum;

    @ApiModelProperty("已完成单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal completedNumPercent;

    @ApiModelProperty("已作废金额")
    private BigDecimal cancelledAmount;

    @ApiModelProperty("已作废金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal cancelledAmountPercent;

    @ApiModelProperty("已作废单据数量")
    private Integer cancelledNum;

    @ApiModelProperty("已作废单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal cancelledNumPercent;

    @ApiModelProperty("已关闭金额")
    private BigDecimal closedAmount;

    @ApiModelProperty("已关闭金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal closedAmountPercent;

    @ApiModelProperty("已关闭单据数量")
    private Integer closedNum;

    @ApiModelProperty("已关闭单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal closedNumPercent;

    @ApiModelProperty("作废中金额")
    private BigDecimal toCancelAmount;

    @ApiModelProperty("作废中金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal toCancelAmountPercent;

    @ApiModelProperty("作废中单据数量")
    private Integer toCancelNum;

    @ApiModelProperty("作废中单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal toCancelNumPercent;

    @ApiModelProperty("关闭中金额")
    private BigDecimal toCloseAmount;

    @ApiModelProperty("关闭中金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal toCloseAmountPercent;

    @ApiModelProperty("关闭中单据数量")
    private Integer toCloseNum;

    @ApiModelProperty("关闭中单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal toCloseNumPercent;

    /**
     * 当前筛选范围内无需付款的采购订单数量。
     */
    @ApiModelProperty("无需付款订单数量")
    private Integer noPaymentNum;

    /**
     * 无需付款订单数量占当前筛选范围全部订单数量的百分比。
     */
    @ApiModelProperty("无需付款订单数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal noPaymentNumPercent;
}
