package com.huake.erp.fms.vo.migration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 销项发票历史数据迁移-备份表行对象
 * <p>对应备份表 fms_output_invoice_bak_20260928（旧 fms_output_invoice 结构），
 * 仅承载迁移需要的列，备份表其余列由 MyBatis 自动忽略</p>
 *
 * @author jiangzc
 * @since 2026-09-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "FmsOutputInvoiceMigrationBakVo", description = "销项发票历史数据迁移-备份表行对象")
public class FmsOutputInvoiceMigrationBakVo {

    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    private Date billDate;

    @ApiModelProperty("单据状态: 1 未完成 2 执行中 3 已完成")
    private Integer billStatus;

    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    private Integer billType;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("电话")
    private String telephone;

    @ApiModelProperty("开户行")
    private String depositBankName;

    @ApiModelProperty("银行账号")
    private String bankAccount;

    @ApiModelProperty("接收邮箱")
    private String invoicingEmail;

    @ApiModelProperty("源单id（历史数据中为开票申请单id）")
    private Long sourceOrderId;

    @ApiModelProperty("源单单号（开票申请单号）")
    private String sourceOrderCode;

    @ApiModelProperty("源制单人")
    private String sourceCreateName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("修改人id（部分开票/已开票时作为开票人）")
    private Long updateBy;

    @ApiModelProperty("是否红单")
    private Boolean isRedBill;

    @ApiModelProperty("冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
