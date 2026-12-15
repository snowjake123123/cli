package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 进项发票-收票信息
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票-收票信息")
public class FmsInputInvoiceEditBaseVo implements Serializable {

    @ApiModelProperty("发票id")
    private Long invoiceId;

    @ApiModelProperty("业务伙伴id")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴名称")
    private String businessPartnerName;

    @ApiModelProperty("发票类型 FmsInvoiceTypeEnum:  1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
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

    @ApiModelProperty("单据日期(暂无数据来源，预留)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态(暂无数据来源，预留)")
    private Integer billStatus;
}
