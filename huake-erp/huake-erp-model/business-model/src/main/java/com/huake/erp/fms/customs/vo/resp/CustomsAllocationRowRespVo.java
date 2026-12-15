package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.DecimalMin;
import java.math.BigDecimal;

/**
 * 配单关系行，既用于查询响应也用于保存入参。
 */
@Getter
@Setter
@ApiModel(value = "CustomsAllocationRowRespVo", description = "配单关系行")
public class CustomsAllocationRowRespVo {
    @ApiModelProperty("报关商品明细 ID")
    private Long customsItemId;

    @ApiModelProperty("报关商品序号")
    private String customsItemNo;

    @ApiModelProperty("配单关系 ID")
    private Long id;

    @ApiModelProperty("销售订单 ID")
    private Long salesOrderId;

    @ApiModelProperty("销售订单号")
    private String salesOrderNo;

    @ApiModelProperty("客户 ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("销售制单人 ID")
    private Long salesPreparedBy;

    @ApiModelProperty("销售制单人名称")
    private String salesPreparedName;

    @ApiModelProperty("销售订单商品明细 ID")
    private Long salesOrderItemId;

    @ApiModelProperty("采购订单 ID")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单号")
    private String purchaseOrderNo;

    @ApiModelProperty("采购订单供货商 ID")
    private Long supplierId;

    @ApiModelProperty("采购订单供货商名称")
    private String supplierName;

    @ApiModelProperty("采购订单商品明细 ID")
    private Long purchaseOrderItemId;

    @ApiModelProperty("进项发票 ID")
    private Long inputInvoiceId;

    @ApiModelProperty("进项发票号")
    private String inputInvoiceNo;

    @ApiModelProperty("进项发票存根，id用于跳转")
    private CustomsRelatedDocumentSimpleRespVo inputInvoice;

    @ApiModelProperty("进项发票商品明细 ID")
    private Long inputInvoiceItemId;

    @ApiModelProperty("进项发票开票数量")
    private BigDecimal invoiceCount;

    @ApiModelProperty("进项发票开票单位")
    private String invoiceUnit;

    @ApiModelProperty("进项发票开票单价")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty("进项发票商品行不含税金额")
    private BigDecimal invoiceAmount;

    @ApiModelProperty("税额")
    private BigDecimal taxAmount;

    @ApiModelProperty(value = "税率id")
    private Long baseDataId;

    @ApiModelProperty(value = "税率")
    private BigDecimal taxRate;

    @ApiModelProperty(value = "税率名称")
    private String taxRateCnName;

    @ApiModelProperty("来源合同协议号")
    private String sourceContractNo;

    @ApiModelProperty("产品型号")
    private String productModel;

    @ApiModelProperty("标准化后的匹配商品名称")
    private String normalizedProductName;

    @ApiModelProperty("匹配来源：AUTO-自动匹配，MANUAL-人工配单")
    private String matchSource;

    @ApiModelProperty("匹配异常机器码")
    private String exceptionCode;

    @ApiModelProperty("匹配异常参数或说明")
    private String exceptionMessage;

    @ApiModelProperty("配单数量")
    @DecimalMin(value = "0.0000000")
    private BigDecimal allocatedQuantity;

    @ApiModelProperty("配单金额")
    @DecimalMin(value = "0.0000000")
    private BigDecimal allocatedAmount;

    @ApiModelProperty("退税率，单位：百分比")
    @DecimalMin(value = "0.0")
    private BigDecimal taxRebateRate;

    /**
     * 配单明细预计退税金额，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;

    public BigDecimal getAllocatedQuantity() {
        return allocatedQuantity == null ? BigDecimal.ZERO : allocatedQuantity;
    }

    public BigDecimal getAllocatedAmount() {
        return allocatedAmount == null ? BigDecimal.ZERO : allocatedAmount;
    }

    public BigDecimal getTaxRebateRate() {
        return taxRebateRate == null ? BigDecimal.ZERO : taxRebateRate;
    }

    public BigDecimal getEstimatedRefundAmount() {
        return estimatedRefundAmount == null ? BigDecimal.ZERO : estimatedRefundAmount;
    }
}
