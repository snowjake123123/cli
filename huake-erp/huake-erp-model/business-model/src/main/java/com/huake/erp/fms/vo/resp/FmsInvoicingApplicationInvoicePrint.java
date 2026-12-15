package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 开票申请单
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Data
public class FmsInvoicingApplicationInvoicePrint implements Serializable {

    @ApiModelProperty(value = "开票名称")
    private String billingName;

    @ApiModelProperty(value = "纳税人识别号")

    private String taxpayerNo;

    @ApiModelProperty(value = "开户行名称")

    private String depositBankName;

    @ApiModelProperty(value = "开户行账号")

    private String depositBankAccount;

    @ApiModelProperty(value = "开票地址")

    private String billingAddress;

    @ApiModelProperty(value = "联系电话")

    private String contactPhone;

    @ApiModelProperty(value = "收票邮箱")
    private String receiveEmail;

    @ApiModelProperty(value = "收票电话")
    private String receivePhone;

}
