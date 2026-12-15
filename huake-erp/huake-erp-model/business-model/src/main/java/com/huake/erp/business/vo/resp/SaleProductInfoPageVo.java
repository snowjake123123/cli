package com.huake.erp.business.vo.resp;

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
 * 客户-销售记录 产品信息
 *
 * @author heyangyang
 * @since 2025-05-09
 */

@Setter
@Getter
@ToString
@ApiModel(description = "客户-销售记录 产品信息")
public class SaleProductInfoPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1273245158298448511L;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("订单编号")
    private String orderCode;

    @ApiModelProperty("订单类型")
    private Integer orderType;

    @ApiModelProperty(name = "单据状态", notes = "状态 请查看枚举 BizOrderStatusEnum")
    private Integer orderStatus;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("数量")
    private BigDecimal quantity;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "产品金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "产品本位币金额")
    private BigDecimal baseCurrencyOrderAmount;




}
