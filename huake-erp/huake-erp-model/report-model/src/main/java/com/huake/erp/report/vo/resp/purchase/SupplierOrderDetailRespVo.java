package com.huake.erp.report.vo.resp.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 供货商采购订单明细。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel("供货商采购订单明细")
public class SupplierOrderDetailRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 采购订单ID，分页记录标识。
     */
    @ApiModelProperty("采购订单ID，分页记录标识")
    private Long orderId;

    /**
     * 采购订单编号。
     */
    @ApiModelProperty("采购订单编号")
    private String orderCode;

    /**
     * 采购订单日期，东八区 yyyy-MM-dd。
     */
    @ApiModelProperty("采购订单日期，东八区 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    /**
     * 采购订单原币金额。
     */
    @ApiModelProperty("采购订单原币金额")
    private BigDecimal totalOrderAmount;

    /**
     * 原币币种ID。
     */
    @ApiModelProperty("原币币种ID")
    private Long currencyId;

    /**
     * 原币币种名称。
     */
    @ApiModelProperty("原币币种名称")
    private String currencyName;

    /**
     * 采购订单本位币金额，与统计一致。
     */
    @ApiModelProperty("采购订单本位币金额，与统计一致")
    private BigDecimal baseCurrencyAmount;

    /**
     * 采购订单原有单据状态值。
     */
    @ApiModelProperty("采购订单原有单据状态值")
    private Integer orderStatus;

    /**
     * 采购订单原有审核状态值。
     */
    @ApiModelProperty("采购订单原有审核状态值")
    private Integer flowState;

    /**
     * 入库状态，0未入库、1部分入库、2已入库。
     */
    @ApiModelProperty("入库状态，0未入库、1部分入库、2已入库")
    private Integer entryStatus;

    /**
     * 付款状态，1已付款、2部分付款、3未付款。
     */
    @ApiModelProperty("付款状态，1已付款、2部分付款、3未付款")
    private Integer paymentStatus;

    /**
     * 收票状态，1未收票、2部分收票、3已收票。
     */
    @ApiModelProperty("收票状态，1未收票、2部分收票、3已收票")
    private Integer invoiceStatus;
}
