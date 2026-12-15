package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票申请单历史数据迁移-老版本关联订单行VO（1 行 → 新版本 1 张关联订单卡片）
 * <p>数据源：fms_invoicing_order（老库只读归档）；
 * 可收金额/已开票金额/未开票金额不迁移（C7）</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoicingApplicationOrderVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long applicationId;

    /**
     * 源单id（销售/内购订单id）
     */
    private Long orderId;

    /**
     * 源单编号
     */
    private String orderCode;

    /**
     * 申请开票金额
     */
    private BigDecimal invoicingAmount;

    private Integer isCancel;

    private Boolean orderFreezeStatus;

    private Long tenantId;
}
