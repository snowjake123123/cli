package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("发票信息")
public class FmsOutputInvoiceEditBaseVo implements Serializable {

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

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

    @ApiModelProperty(value = "联系电话")
    private String contactPhone;

    @ApiModelProperty(value = "收票邮箱")
    private String receiveEmail;

    @ApiModelProperty(value = "收票电话")
    private String receivePhone;


}
