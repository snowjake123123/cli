package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-11-29
 */
@Setter
@Getter
@ToString
@ApiModel("发票二维码识别返回结果")
public class FmsInvoiceScanResultVo {

    @ApiModelProperty("发票来源 0 增值税发票管理系统 1 电子发票服务平台")
    private Integer billType;

    @ApiModelProperty("发票代码")
    private String invoiceName;

    @ApiModelProperty("发票号码")
    private String invoiceNum;

    @ApiModelProperty("合计金额")
    private BigDecimal invoiceAmount;

    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty(name = "是否含税", notes = "0否 1 是")
    private Boolean isTax;

    @ApiModelProperty("发票校验码")
    private String invoiceCheckCode;

    @ApiModelProperty(value = "含税金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty("是否可修改")
    private Boolean allowModify;
}
