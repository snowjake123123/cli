package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 进项发票确认核销-收票信息
 * （对应销项 FmsOutputInvoiceConfirmBaseVo；进项无开票人/开票日期，业务伙伴为供货商）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票确认核销-收票信息")
public class FmsInputInvoiceConfirmBaseVo implements Serializable {

    @ApiModelProperty("业务伙伴id（供货商）")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴名称")
    private String businessPartnerName;

    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    private Integer billType;

    @ApiModelProperty("开票名称")
    private String billingName;

    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    @ApiModelProperty("开户行名称")
    private String depositBankName;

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
}
