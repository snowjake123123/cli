package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 电商订单列表统计查询对象
 *
 * @author 杨海生
 * @since 2026-04-23
 */
@Getter
@Setter
public class BizEcommerceOrderCorrelationVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单id
     */
    private Long orderId;

    /**
     * 本位币订单金额
     */
    private BigDecimal baseCurrencyTotalOrderAmount;

    /**
     * 币别名称
     */
    private String currencyName;

    /**
     * 原币兑组织本位币的提交快照，同币为 1。
     */
    private BigDecimal submitDateRate;

    /**
     * 原换算日期，沿用原单提交日期；历史缺失时追溯创建日期。
     */
    private Date rateDate;
}
