package com.huake.erp.business.vo.resp.report;

import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单收款分析数据
 *
 * @author heyangyang
 * @since 2024-11-01
 */
@Getter
@Setter
public class BizOrderDateStatisticReceiveRespVo extends BizBatchCurrencySubmitVo implements Serializable {

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     *
     * @see BizOrderCollectionStatusEnum
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    /**
     * 本位币
     */
    @ApiModelProperty(value = "本位币")
    private BigDecimal baseCurrencyOrderAmount;

}
