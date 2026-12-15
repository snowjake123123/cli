package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票申请单历史数据迁移-源单产品明细VO（内销/出口订单产品行通用，取源单当前最新版本 C8）
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoicingApplicationSourceProductVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 源单id
     */
    private Long orderId;

    /**
     * 产品id
     */
    private Long productId;

    private String pdCode;

    private String pdCnName;

    private String pdEnName;

    private String pdCnModel;

    private String pdEnModel;

    private String specsCnName;

    private String specsEnName;

    private String meterUnitName;

    private String meterUnitSymbol;

    /**
     * 产品数量（内销 bdop.count / 出口 beop.quantity）
     */
    private BigDecimal standardCount;

    private BigDecimal giveawayCount;

    /**
     * 产品单价
     */
    private BigDecimal pdUnitPrice;

    /**
     * 产品金额（内销 bdop.order_amount / 出口 beop.order_amount）
     */
    private BigDecimal pdAmount;

    /**
     * 产品本位币金额
     */
    private BigDecimal pdBaseCurrencyAmount;
}
