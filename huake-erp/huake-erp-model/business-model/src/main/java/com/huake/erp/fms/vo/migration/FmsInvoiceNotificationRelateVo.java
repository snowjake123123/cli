package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票通知单历史数据迁移-老版本关联单据行VO
 * <p>数据源：旧关联表 fms_invoice_notification_relate（老库只读归档）；
 * 老行 1 条 → 新版本 1 张关联订单卡片，卡片「申请开票金额」= 该行收票信息价税合计之和</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoiceNotificationRelateVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long invoiceId;

    /**
     * 关联单据对应的源单id（采购订单id）
     */
    private Long relateOrderId;

    /**
     * 单据编号
     */
    private String sourceOrderCode;

    /**
     * 源单类型（老库存 varchar，如 "3"=采购订单）
     */
    private String sourceOrderType;

    private Long sourceCreateBy;

    /**
     * 单据人（源制单人）
     */
    private String sourceCreateName;

    private Long supplierId;

    private String supplierCode;

    private String supplierName;

    /**
     * 订单金额
     */
    private BigDecimal totalOrderAmount;

    /**
     * 订单币别（交易币别）
     */
    private String currencyName;

    /**
     * 采购类型：0 出口采购 1 内销采购 2 库存采购 3 其他采购
     */
    private Integer purchaseType;

    /**
     * 厂家型号
     */
    private String factoryNum;

    private Integer isCancel;

    private Long tenantId;
}
