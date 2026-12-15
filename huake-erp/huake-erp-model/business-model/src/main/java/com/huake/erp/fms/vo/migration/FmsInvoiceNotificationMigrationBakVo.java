package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票通知单历史数据迁移-老版本主表VO
 * <p>数据源：备份表 fms_invoice_notification_bak_20260830（老库只读归档）</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoiceNotificationMigrationBakVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long invoiceId;

    /**
     * 单据编号（老编号原值迁移，作为迁移映射键）
     */
    private String invoiceCode;

    /**
     * 单据日期
     */
    private Date orderDate;

    /**
     * 老单据状态：1未完成 2执行中 3已完成 5已作废（仅 1/2/3 参与迁移）
     */
    private Integer orderStatus;

    private Long applicantId;

    private String applicantName;

    private Long deptId;

    private String deptName;

    /**
     * 价税合计（老） → 新申请开票总额
     */
    private BigDecimal totalInvoiceAmount;

    /**
     * 发票类型（老枚举，迁移时映射到新枚举）
     */
    private Integer billType;

    private String taxpayerNo;

    private String depositBankName;

    private String depositBankAccount;

    private String billingAddress;

    /**
     * 老页面「联系人」 → 新「联系电话」
     */
    private String contactPhone;

    private String receiveEmail;

    private String remark;

    private Long orgId;

    private Long tenantId;

    private Long createBy;

    private String createName;

    private Date createTime;
}
