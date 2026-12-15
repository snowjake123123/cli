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
 * @since 2026-08-28
 */

@Getter
@Setter
@ApiModel("财务-进项发票-可关联单据返回VO")
public class FmsInputRelOrderPageRespVo implements Serializable {

    @ApiModelProperty("关联订单单据id")
    private Long relOrderId;

    @ApiModelProperty("关联订单单据编号")
    private String relOrderCode;

    @ApiModelProperty("关联订单单据类型 采购订单/委外订单/物流结算单/付款申请单/费用报销单/差旅报销单")
    private Integer relOrderType;

    @ApiModelProperty("关联订单版本")
    private Integer relOrderVersion;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty("原币兑组织本位币的提交汇率")
    private BigDecimal relSubmitDateRate;

    @ApiModelProperty("关联订单制单人id")
    private Long relOrderCreateBy;

    @ApiModelProperty("关联订单制单人")
    private String relOrderCreateName;

    @ApiModelProperty("订单金额")
    private BigDecimal relOrderAmount;

    @ApiModelProperty("订单币别")
    private String relOrderCurrency;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal relBaseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String relBaseCurrency;

    @ApiModelProperty
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("未开票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("已收票金额")
    private BigDecimal invoicedAmount;
}
