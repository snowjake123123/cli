package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Getter
@Setter
public class FmsInputInvoiceUpsertBaseVo implements Serializable {

    @ApiModelProperty(value = "主键id")
    @NotNull(message = "{NotNull.FmsInvoicingApplication.applicationId}", groups = {UpdateGroup.class})
    private Long invoiceId;

    @ApiModelProperty("乐观锁版本号（修改时必传，编辑详情回传）")
    @NotNull(message = "{NotNull.FmsInvoicingApplication.version}", groups = {UpdateGroup.class})
    private Integer version;

    @ApiModelProperty("业务伙伴(伙伴ID)")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴(伙伴名称)")
    private String businessPartnerName;

    @ApiModelProperty("业务伙伴(伙伴编码)")
    private String businessPartnerCode;

    @ApiModelProperty("业务伙伴类型：FmsInvoiceBusinessPartnerEnum：1 供货商，2 承运商，3 收款账户名，4 制单人，5 无")
    private Integer businessPartnerType;

    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    private Integer billType;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")
    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")
    private String depositBankAccount;

    @ApiModelProperty("开票地址")
    private String billingAddress;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("收票邮箱")
    private String receiveEmail;

    @ApiModelProperty("收票电话")
    private String receivePhone;

    @ApiModelProperty("单据类型 采购订单/委外订单/物流结算单/付款申请单/费用报销单/差旅报销单")
    @NotNull(message = "{NotNull.FmsInputInvoiceAddBaseVo.relOrderType}")
    private Integer relOrderType;

    @ApiModelProperty("备注")
    private String remark;


}
