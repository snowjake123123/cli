package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 供货商询价关联成交销售订单，单据类型与ID共同标识订单。
 *
 * @author kimi0614
 * @since 2026-11-06
 */
@Getter
@Setter
@ApiModel("供货商询价关联成交销售订单")
public class SupplierConvertedOrderRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 正式成交销售订单ID。
     */
    @ApiModelProperty("正式成交销售订单ID")
    private Long orderId;

    /**
     * 销售订单类型，12内销、13出口。
     */
    @ApiModelProperty("销售订单类型，12内销、13出口")
    private Integer orderType;

    /**
     * 正式成交销售订单编号，保留与类型及ID的对应关系。
     */
    @ApiModelProperty("正式成交销售订单编号，保留与类型及ID的对应关系")
    private String orderCode;
}
