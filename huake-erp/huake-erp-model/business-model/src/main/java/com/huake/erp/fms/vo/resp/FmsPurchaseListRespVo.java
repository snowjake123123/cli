package com.huake.erp.fms.vo.resp;


import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票通知选单响应
 *
 * @author kimi
 * @since 2023-04-11
 **/
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(description = "开票通知单 采购订单下拉选单", value = "FmsPurchaseListRespVo")
public class FmsPurchaseListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8346286730631294856L;

    @ApiModelProperty("关联订单单据id")
    private Long relOrderId;

    @ApiModelProperty("关联订单单据编号")
    private String relOrderCode;

    @ApiModelProperty("关联订单单据类型 采购订单")
    private Integer relOrderType = 3;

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

    @ApiModelProperty("是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

}
