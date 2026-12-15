package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 配单详情销售订单分组。
 */
@Getter
@Setter
@ApiModel(value = "CustomsSalesOrderGroupRespVo", description = "配单详情销售订单分组")
public class CustomsSalesOrderGroupRespVo {

    @ApiModelProperty("销售订单 ID")
    private Long salesOrderId;

    @ApiModelProperty("销售订单号")
    private String salesOrderNo;

    @ApiModelProperty("来源合同协议号")
    private String sourceContractNo;

    @ApiModelProperty("客户 ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("销售制单人 ID")
    private Long salesPreparedBy;

    @ApiModelProperty("销售制单人名称")
    private String salesPreparedName;

    @ApiModelProperty("销项发票对象列表，id为发票存根跳转ID")
    private List<CustomsRelatedDocumentSimpleRespVo> outputInvoices;

    @ApiModelProperty("采购订单分组列表")
    private List<CustomsPurchaseOrderGroupRespVo> purchaseOrders;

    /**
     * 销售订单分组预计退税金额，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("销售订单预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;
}
