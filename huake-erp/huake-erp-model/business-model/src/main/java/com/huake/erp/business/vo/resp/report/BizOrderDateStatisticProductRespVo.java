package com.huake.erp.business.vo.resp.report;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 产品数据获取
 *
 * @author heyangyang
 * @since 2024-11-02
 */
@Getter
@Setter
public class BizOrderDateStatisticProductRespVo extends BizBatchCurrencySubmitVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品数量")
    private BigDecimal quantity;

    @ApiModelProperty(value = "订单产品金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "本位币")
    private BigDecimal baseCurrencyOrderAmount;

}
