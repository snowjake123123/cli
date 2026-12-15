package com.huake.erp.bp.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 供货商档案-成交记录列表响应（按订单）
 *
 * @author jiangzc
 * @since 2023-04-17
 */
@Setter
@Getter
@ToString
@ApiModel("供货商档案-成交记录列表响应（按订单）")
public class PdSupplierDealOrderRecords {

    @ApiModelProperty("采购订单id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("单据类型")
    private String orderType = "采购订单";

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @ApiModelProperty("业务类型")
    private Integer purchaseType;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("总金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("采购负责人")
    private String purchasingManager;

    @ApiModelProperty("客户Id")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("销售负责人")
    private String salesManager;

}
