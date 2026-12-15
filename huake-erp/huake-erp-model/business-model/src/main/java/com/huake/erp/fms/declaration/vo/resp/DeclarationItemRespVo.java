package com.huake.erp.fms.declaration.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 退税申报明细响应，对应详情页报关明细页签。
 */
@Getter
@Setter
public class DeclarationItemRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("申报批次主表ID")
    private Long batchId;

    @ApiModelProperty("行号")
    private Integer lineNo;

    @ApiModelProperty("出口发票号")
    private String exportInvoiceNo;

    @ApiModelProperty("退税额，本行预估退税金额")
    private BigDecimal estimatedRefundAmount;

    @ApiModelProperty("出口货物报关单号")
    private String customsNo;

    @ApiModelProperty("报关单号，出口货物报关单号剔除末尾3位商品项号，用于跳转电子报关单")
    private String sysCustomsNo;

    @ApiModelProperty("代理出口货物证明号")
    private String agencyExportCertNo;

    @ApiModelProperty("出口日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date exportDate;

    @ApiModelProperty("出口商品代码，即HS编码")
    private String hsCode;

    @ApiModelProperty("出口商品名称")
    private String productName;

    @ApiModelProperty("计量单位")
    private String unit;

    @ApiModelProperty("出口数量")
    private BigDecimal exportQuantity;

    @ApiModelProperty("美元离岸价")
    private BigDecimal usdFobAmount;

    @ApiModelProperty("是否暂不办理：0否、1是")
    private Integer suspendFlag;
}
