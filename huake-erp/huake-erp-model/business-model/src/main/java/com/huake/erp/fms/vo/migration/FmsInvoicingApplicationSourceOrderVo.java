package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票申请单历史数据迁移-源单订单头VO（内销/出口订单通用）
 * <p>卡片「订单金额/订单币别/制单人/版本」从源单当前最新版本取数；
 * 卡片「本位币金额」取源单本位币订单金额、「本位币别」固定 CNY（系统本位币）</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoicingApplicationSourceOrderVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orderId;

    private String orderCode;

    private Date documentDate;

    private Integer documentStatus;

    /**
     * 订单金额
     */
    private BigDecimal totalOrderAmount;

    /**
     * 订单币别（内销 currency_type / 出口 currency_name）
     */
    private String currencyType;

    /**
     * 本位币订单金额
     */
    private BigDecimal baseCurrencyTotalOrderAmount;

    /**
     * 源单版本
     */
    private Integer version;

    /**
     * 源制单人id（源单制单人 prepared_by）
     */
    private Long sourceCreatorId;

    /**
     * 源制单人名称
     */
    private String sourceCreatorName;

    private Long orgId;

    private Long tenantId;
}
