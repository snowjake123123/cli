package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-10-30
 */
@Getter
@Setter
@ToString
public class BizPurchaseInfosForSaleProfitDTO {

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "销售订单ID")
    private Long saleOrderId;

    @ApiModelProperty(value = "销售订单类型")
    private String saleOrderType;

    @ApiModelProperty(value = "订单编码")
    private String orderCode;

    @ApiModelProperty(value = "货币名称")
    private String currencyName;

    @ApiModelProperty(value = "提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty(value = "制单人")
    private String preparedName;
    private Long preparedBy;

    @ApiModelProperty(value = "产品详情ID")
    private Long pdId;

    @ApiModelProperty(value = "采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayNum;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "销售数量")
    private BigDecimal saleNum;

    @ApiModelProperty(value = "订单价格")
    private BigDecimal orderPrice;

    @ApiModelProperty(value = "销售数量对应金额")
    private BigDecimal actualSaleAmount;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;
}
