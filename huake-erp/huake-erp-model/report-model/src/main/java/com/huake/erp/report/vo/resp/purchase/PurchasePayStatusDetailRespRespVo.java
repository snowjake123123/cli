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
 * 采购订单执行分析报表数据响应实体类(付款状态)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表数据响应实体类(付款状态)")
public class PurchasePayStatusDetailRespRespVo extends PurchaseExecutionDetailBaseRespVo {

    @Serial
    private static final long serialVersionUID = 273256179592079507L;

    @ApiModelProperty("已付款金额")
    private BigDecimal paidAmount;

    @ApiModelProperty("已付款金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal paidAmountPercent;

    @ApiModelProperty("已付款单据数量")
    private Integer paidNum;

    @ApiModelProperty("已付款单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal paidNumPercent;

    @ApiModelProperty("部分付款金额")
    private BigDecimal partPayAmount;

    @ApiModelProperty("部分付款金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal partPayAmountPercent;

    @ApiModelProperty("部分付款单据数量")
    private Integer partPayNum;

    @ApiModelProperty("部分付款单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal partPayNumPercent;

    @ApiModelProperty("未付款金额")
    private BigDecimal unPayAmount;

    @ApiModelProperty("未付款金额占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unPayAmountPercent;

    @ApiModelProperty("未付款单据数量")
    private Integer unPayNum;

    @ApiModelProperty("未付款单据数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal unPayNumPercent;

    /**
     * 当前制单人无需付款的采购订单数量。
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
