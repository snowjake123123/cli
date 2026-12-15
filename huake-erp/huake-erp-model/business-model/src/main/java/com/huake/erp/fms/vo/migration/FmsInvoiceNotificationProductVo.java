package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票通知单历史数据迁移-老版本收票信息行VO（方案 A：迁入新卡片「开票明细」）
 * <p>数据源：fms_invoice_notification_product（老库只读归档）；
 * 项目名称←产品名称、单位←开票单位、数量←开票数量、单价←开票单价、金额←价税合计，税率/税额置空由用户补录</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoiceNotificationProductVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long invoiceId;

    /**
     * 对应关联单据行的 relate_order_id（源单采购订单id）
     */
    private Long relateOrderId;

    /**
     * 产品名称 → 项目名称
     */
    private String pdCnName;

    /**
     * 开票单位 → 单位
     */
    private String invoiceMeterUnitName;

    /**
     * 开票数量 → 数量
     */
    private BigDecimal invoiceNum;

    /**
     * 开票单价 → 单价
     */
    private BigDecimal invoiceUnitPrice;

    /**
     * 老税率（方案 A 置空不迁移，由用户补录）
     */
    private BigDecimal taxRate;

    /**
     * 老税额（方案 A 置空不迁移）
     */
    private BigDecimal taxAmount;

    /**
     * 价税合计 → 金额
     */
    private BigDecimal priceTax;
}
