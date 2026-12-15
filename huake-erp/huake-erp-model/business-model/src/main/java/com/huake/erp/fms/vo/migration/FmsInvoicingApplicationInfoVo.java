package com.huake.erp.fms.vo.migration;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 开票申请单历史数据迁移-老版本开票信息VO（1 : 1）
 * <p>数据源：fms_invoicing_info（老库只读归档）；按新版本同名字段取数（C5）</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Getter
@Setter
public class FmsInvoicingApplicationInfoVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long applicationId;

    /**
     * 开票名称 → 新开票名称（C4：老版本字段为「开票名称」）
     */
    private String billingName;

    /**
     * 纳税人识别号（C6：直接对应迁移）
     */
    private String taxpayerNo;

    /**
     * 开票地址
     */
    private String billingAddress;

    /**
     * 电话 → 新联系电话
     */
    private String telephone;

    /**
     * 开户行名称
     */
    private String bankName;

    /**
     * 银行账号 → 新开户行账号
     */
    private String bankAccount;

    /**
     * 接受邮箱 → 新收票邮箱
     */
    private String invoicingEmail;
}
