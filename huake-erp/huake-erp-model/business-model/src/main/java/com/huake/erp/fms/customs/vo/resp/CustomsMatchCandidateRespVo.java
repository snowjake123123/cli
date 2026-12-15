package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 自动匹配候选单据。
 */
@Getter
@Setter
public class CustomsMatchCandidateRespVo {
    @ApiModelProperty("销售订单 ID")
    private Long salesOrderId;

    @ApiModelProperty("销售订单号")
    private String salesOrderNo;

    @ApiModelProperty("销售订单商品明细 ID")
    private Long salesOrderItemId;

    @ApiModelProperty("采购订单 ID")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单号")
    private String purchaseOrderNo;

    @ApiModelProperty("采购订单商品明细 ID")
    private Long purchaseOrderItemId;

    @ApiModelProperty("进项发票 ID")
    private Long inputInvoiceId;

    @ApiModelProperty("进项发票号")
    private String inputInvoiceNo;

    @ApiModelProperty("进项发票存根，id用于跳转")
    private CustomsRelatedDocumentSimpleRespVo inputInvoice;

    @ApiModelProperty("进项发票关联商品行 ID")
    private Long inputInvoiceItemId;

    @ApiModelProperty("进项发票开票数量")
    private BigDecimal invoiceCount;

    @ApiModelProperty("进项发票开票单位")
    private String invoiceUnit;

    @ApiModelProperty("进项发票开票单价")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty("进项发票商品行不含税金额")
    private BigDecimal invoiceAmount;

    @ApiModelProperty("来源合同协议号")
    private String sourceContractNo;


    @ApiModelProperty("标准化后的匹配商品名称")
    private String normalizedProductName;

    @ApiModelProperty("客户 ID")
    private Long customerId;

    @ApiModelProperty("客户名称快照")
    private String customerName;

    @ApiModelProperty("销售订单制单人 ID")
    private Long salesPreparedBy;

    @ApiModelProperty("销售订单制单人名称快照")
    private String salesPreparedName;

    @ApiModelProperty("销项发票号聚合值")
    private String outputInvoiceNo;

    @ApiModelProperty("销项发票来源业务ID")
    private Long outputInvoiceSourceId;

    @ApiModelProperty("销项发票存根，id用于跳转")
    private CustomsRelatedDocumentSimpleRespVo outputInvoice;

    @ApiModelProperty("匹配商品编码")
    private String productCode;

    @ApiModelProperty("匹配商品名称")
    private String productName;

    @ApiModelProperty("产品规格")
    private String productSpec;

    @ApiModelProperty("产品型号")
    private String productModel;
}
