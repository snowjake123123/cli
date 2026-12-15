package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel(value = "FmsInputRelatedDocsEditVo", description = "相关单据-返回VO")
public class FmsInputRelatedDocsEditVo implements Serializable {

    @ApiModelProperty(value = "进项发票id")
    private Long invoiceOrderId;

    @ApiModelProperty(value = "关联单据id")
    private Long relOrderId;

    @ApiModelProperty(value = "单据编号")
    private String relOrderCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据类型：采购订单/物流结算单/付款申请单/费用报销单等")
    private Integer relOrderType;

    @ApiModelProperty(value = "单据状态")
    private Integer billStatus;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal relOrderAmount;

    @ApiModelProperty(value = "订单币别")
    private String relOrderCurrency;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal relBaseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;

//    @ApiModelProperty(value = "付款状态：0未付款 1部分付款 2已付款")
//    private Integer paymentStatus;
//
//    @ApiModelProperty(value = "已付款金额")
//    private BigDecimal paidAmount;

    @ApiModelProperty(value = "收票状态：1未收票 2部分收票 3已收票")
    private Integer invoicedStatus;

    @ApiModelProperty(value = "未收票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;
}
