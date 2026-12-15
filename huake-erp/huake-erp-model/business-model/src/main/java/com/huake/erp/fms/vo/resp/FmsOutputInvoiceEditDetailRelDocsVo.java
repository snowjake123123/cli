package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel(description = "出库单编辑详情关联单据")
public class FmsOutputInvoiceEditDetailRelDocsVo {

    @ApiModelProperty("关联单据id（源单主键ID：销售订单id）")
    private Long relDocId;

    @ApiModelProperty("单据编号")
    private String docCode;

    @ApiModelProperty("单据日期")
    private Date docDate;

    @ApiModelProperty("单据类型：内销订单/出口订单")
    private String docType;

    @ApiModelProperty("单据状态文本，如：执行中、已完成、关闭中")
    private String docStatus;

    @ApiModelProperty("订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("订单币别")
    private String orderCurrency;

    @ApiModelProperty("订单本位币金额")
    private BigDecimal orderBaseCurrencyAmount;

    @ApiModelProperty("本币币别")
    private String baseCurrency;

    @ApiModelProperty("收款状态：未收款、部分收款、全部收款")
    private String receiveStatus;

    @ApiModelProperty("已收款金额")
    private BigDecimal receivedAmount;

    @ApiModelProperty("开票状态：未开票、部分开票、全部开票")
    private String invoiceStatus;

    @ApiModelProperty("未开票金额")
    private BigDecimal unInvoicedAmount;

}
