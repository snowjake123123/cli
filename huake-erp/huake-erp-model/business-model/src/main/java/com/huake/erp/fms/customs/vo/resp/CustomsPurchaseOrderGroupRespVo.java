package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 配单详情采购订单分组。
 */
@Getter
@Setter
@ApiModel(value = "CustomsPurchaseOrderGroupRespVo", description = "配单详情采购订单分组")
public class CustomsPurchaseOrderGroupRespVo {
    @ApiModelProperty("采购订单 ID")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单号")
    private String purchaseOrderNo;

    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty("进项发票对象列表，id为发票存根跳转ID")
    private List<CustomsRelatedDocumentSimpleRespVo> inputInvoices;

    @ApiModelProperty("该采购订单下的配单明细")
    private List<CustomsAllocationRowRespVo> allocations;

    /**
     * 采购订单分组预计退税金额，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("采购订单预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;
}
