package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购订单生成付款申请单需要的参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-26
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单生成付款申请单需要的参数实体类")
public class BizPurchaseGeneratePaymentRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4995673737205669511L;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("订单编号")
    private String orderCode;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @ApiModelProperty("申请单状态")
    private Integer requestStatus;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名")
    private String preparedName;

    @ApiModelProperty("是否含税")
    private Boolean tax;

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单")
    private String saleOrderCode;

    @ApiModelProperty("单据来源类型；0：新增 12：内销 13：出口 -1：合并")
    private Integer saleOrderType;

}
