package com.huake.erp.report.vo.resp.purchase;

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
 * 采购对账
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-21
 */
@Getter
@Setter
@ToString
@ApiModel("采购对账报表响应实体类")
public class PurchaseReconciliationDetailRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -2111036656116598124L;

    @ApiModelProperty("采购订单id")
    private Long orderId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("采购单号")
    private String orderCode;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @ApiModelProperty("订单本位币金额")
    private BigDecimal baseCurrencyAmount = BigDecimal.ZERO;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("采购部门")
    private String deptName;

    /**
     * 付款状态：1已付款、2部分付款、3未付款、4无需付款。
     */
    @ApiModelProperty("付款状态：1已付款、2部分付款、3未付款、4无需付款")
    private Integer paymentStatus;

    @ApiModelProperty("已付款金额")
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @ApiModelProperty("未付款金额")
    private BigDecimal unpaidAmount = BigDecimal.ZERO;

    @ApiModelProperty("入库状态 0-未入库 1-部分入库 2-已入库")
    private Integer entryStatus;

    @ApiModelProperty("已入库金额")
    private BigDecimal entryAmount = BigDecimal.ZERO;

    /**
     * 收票状态：1未收票、2部分收票、3已收票、4无需收票。
     */
    @ApiModelProperty("收票状态：1未收票、2部分收票、3已收票、4无需收票")
    private Integer invoiceStatus;

    @ApiModelProperty("已收票金额")
    private BigDecimal receivedInvoiceAmount = BigDecimal.ZERO;

    @ApiModelProperty("未收票金额")
    private BigDecimal unreceivedInvoiceAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty(value = "币别名称")
    private String currencyName;

}
