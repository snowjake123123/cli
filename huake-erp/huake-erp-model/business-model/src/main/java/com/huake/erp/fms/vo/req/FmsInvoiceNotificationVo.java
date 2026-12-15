package com.huake.erp.fms.vo.req;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票通知单基础信息vo
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Setter
@Getter
@ToString
@NoArgsConstructor
@ApiModel(value = "FmsInvoiceNotificationVo", description = "开票通知单基础信息vo")
public class FmsInvoiceNotificationVo implements Serializable {
    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.FmsInvoiceNotificationVo.invoiceId}", groups = {UpdateGroup.class})
    private Long invoiceId;

    @ApiModelProperty("乐观锁版本号（修改时必传，编辑详情回传）")
    @NotNull(message = "{NotNull.FmsInvoiceNotificationVo.version}", groups = {UpdateGroup.class})
    private Integer version;

    @ApiModelProperty("单据编号")
    private String invoiceCode;

    @ApiModelProperty("单据日期")
    @NotNull(message = "{NotNull.FmsInvoiceNotificationVo.orderDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("单据状态 1未完成3已完成")
    private Integer orderStatus;

    @ApiModelProperty("业务伙伴id")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴编码")
    private String businessPartnerCode;

    @ApiModelProperty("业务伙伴名称")
    private String businessPartnerName;

    @ApiModelProperty("申请人")
    private Long applicantId;

    @ApiModelProperty("申请人")
    private String applicantName;

    @ApiModelProperty("申请部门id")
    private Long deptId;

    @ApiModelProperty("申请部门名称")
    private String deptName;

    @ApiModelProperty("申请开票总额（关联单据申请开票金额合计，详情反参回填）")
    private BigDecimal totalInvoiceAmount;

    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum: 1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
    private Integer billType;

    /**
     * ************************
     * 开票信息
     *****************************/

    @NotBlank(message = "{NotBlank.FmsInvoiceNotificationVo.invoiceName}")
    @ApiModelProperty("开票名称")
    private String billingName;

    @NotBlank(message = "{NotBlank.FmsInvoiceNotificationVo.taxpayerRegistrationNo}")
    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @NotBlank(message = "{NotBlank.FmsInvoiceNotificationVo.bankDeposit}")
    @ApiModelProperty("开户行名称")
    private String depositBankName;

    @NotBlank(message = "{NotBlank.FmsInvoiceNotificationVo.bankAccountNo}")
    @ApiModelProperty("开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("收票邮箱")
    private String receiveEmail;

    @ApiModelProperty("收票电话")
    private String receivePhone;

    @ApiModelProperty("通知备注")
    @Size(max = 100, message = "{Size.FmsInvoiceNotificationVo.remarks}")
    private String remark;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("发送状态： 0 未发送， 1 已发送")
    private Integer sendStatus;
}
