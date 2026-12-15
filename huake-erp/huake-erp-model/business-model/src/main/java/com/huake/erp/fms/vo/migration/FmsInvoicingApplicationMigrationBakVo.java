package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票申请单历史数据迁移-老版本主表VO
 * <p>数据源：备份表 fms_invoicing_application_bak_20260819（老库只读归档）；
 * 仅迁移单据状态 = 未完成/执行中/已完成（document_status IN 1,2,3），已作废不迁移</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoicingApplicationMigrationBakVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long applicationId;

    /**
     * 单据编号（老编号原值迁移，作为迁移映射键）
     */
    private String code;

    /**
     * 单据日期
     */
    private Date documentDate;

    /**
     * 老审核状态（C2：迁移到新版本「单据状态」，值域与新版一致原值迁移）
     */
    private Integer flowState;

    /**
     * 老单据状态（不迁移，仅用于迁移范围过滤：1未完成 2执行中 3已完成）
     */
    private Integer documentStatus;

    /**
     * 发票票种：0 增值税普通发票 1 增值税专用发票
     */
    private Integer invoiceType;

    private Long customerId;

    private String customerCode;

    private String customerName;

    /**
     * 老开票金额 → 新申请开票总额
     */
    private BigDecimal invoicingAmount;

    private Long deptId;

    private String deptName;

    private String remark;

    private Long orgId;

    private Long tenantId;

    private Long createBy;

    private String createName;

    private Date createTime;
}
