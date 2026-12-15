package com.huake.erp.business.vo.resp.report;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 订单金额趋势分析数据返回
 *
 * @author heyangyang
 * @since 2024-11-02
 */
@Getter
@Setter
public class BizOrderDateStatisticAmountRespVo extends BizBatchCurrencySubmitVo implements Serializable {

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
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    private Date documentDate;

}
