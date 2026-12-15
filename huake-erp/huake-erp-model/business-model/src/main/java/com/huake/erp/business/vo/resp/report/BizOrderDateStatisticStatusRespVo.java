package com.huake.erp.business.vo.resp.report;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 内销/出口订单 状态及金额分析
 *
 * @author heyangyang
 * @since 2024-11-01
 */
@Getter
@Setter
public class BizOrderDateStatisticStatusRespVo extends BizBatchCurrencySubmitVo implements Serializable {


    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    /**
     * 本位币
     */
    @ApiModelProperty(value = "本位币")
    private BigDecimal baseCurrencyOrderAmount;

    /**
     * 单据状态: 1 未完成 2 执行中 3 已完成 4 已作废
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 2 执行中 3 已完成 4 已作废 5 关闭状态")
    private Integer documentStatus;

}
