package com.huake.erp.fms.vo.resp;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-08-13
 */

@Getter
@Setter
@ApiModel(value = "FmsOutputRelatedDocsEditVo", description = "相关单据-销售订单返回VO")
public class FmsOutputRelatedDocsEditVo implements Serializable {

    @ApiModelProperty(value = "销项发票id")
    private Long invoiceOrderId;

    @ApiModelProperty(value = "销售订单id")
    private Long saleOrderId;

    @ApiModelProperty(value = "单据编号")
    private String saleOrderCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date saleOrderDate;

    @ApiModelProperty(value = "单据类型：12内销订单，13出口订单")
    private Integer orderType;

    @ApiModelProperty(value = "单据状态")
    private Integer documentStatus;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    private String orderCurrency;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyOrderAmount;

    @ApiModelProperty(value = "收款状态：0未收款 1部分收款 2已收款")
    private Integer receiptStatus;

    @ApiModelProperty(value = "已收款金额")
    private BigDecimal receiptAmount;

    @ApiModelProperty(value = "开票状态：0未开票 1部分开票 2已开票")
    private Integer invoicedStatus;

    @ApiModelProperty(value = "未开票金额")
    private BigDecimal unInvoicedAmount;
}
