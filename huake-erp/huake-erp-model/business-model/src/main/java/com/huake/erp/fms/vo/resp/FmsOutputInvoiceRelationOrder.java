package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 销项发票详情-关联订单反参
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Setter
@Getter
@ToString
@ApiModel("销项发票详情-关联订单反参")
public class FmsOutputInvoiceRelationOrder {
    @ApiModelProperty(value = "发票id")
    private Long invoiceId;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "销售订单id")
    private Long orderId;

    @ApiModelProperty(value = "销售订单编号")
    private String orderCode;

    @ApiModelProperty(value = "销售订单类型")
    private Integer orderType;

    /**
     * 源制单人ID
     */
    @ApiModelProperty("源制单人ID")
    private Long preparedBy;

    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String preparedName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "产品金额合计")
    private BigDecimal totalProductAmount;

    @ApiModelProperty(value = "费用金额合计")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty(value = "币别")
    private String currencyType;

    @ApiModelProperty(value = "已开票金额")
    private BigDecimal invoicingAmount;

    @ApiModelProperty(value = "未开票金额 (订单金额 - 开票金额)")
    private BigDecimal unvoicedAmount;

    @ApiModelProperty(value = "申请开票金额")
    private BigDecimal currentInvoicingAmount;

    /**
     * 出运状态 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty(value = "出运状态 0 未出运 1 部分出运  2 已出运")
    private Integer shipmentStatus;

    @ApiModelProperty(value = "是否作废，false 未作废，true 已作废")
    private Integer isCancel;

    @ApiModelProperty("关联订单-收款认领单")
    private List<FmsOutputInvoiceRelationClaim> claimList;

    @ApiModelProperty("关联订单-出库单")
    private List<FmsOutputInvoiceRelationOutboundDelivery> deliveryList;

}
