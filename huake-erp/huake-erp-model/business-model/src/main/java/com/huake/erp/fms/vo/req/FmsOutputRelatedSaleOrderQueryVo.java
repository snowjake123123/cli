package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-13
 */

@Getter
@Setter
@ApiModel(value = "RelatedSaleOrderQueryVO", description = "相关单据查询入参，不分页")
public class FmsOutputRelatedSaleOrderQueryVo {

    @ApiModelProperty(value = "客户ID", required = true)
    private Long customerId;

    @ApiModelProperty(value = "已选中的销项发票")
    private List<Long> selectedInvoiceIds;

    @ApiModelProperty(value = "已选中的销售订单（需要从结果中排除掉）")
    private List<Long> selectedSaleOrderIds;

    // ---------------- 5个漏斗条件 ----------------
    @ApiModelProperty(value = "单据类型：12内销订单，13出口订单")
    private List<Integer> orderType;

    @ApiModelProperty(value = "单据状态")
    private List<Integer> documentStatus;

    @ApiModelProperty(value = "订单币别")
    private List<String> orderCurrency;

    @ApiModelProperty(value = "收款状态：0未收款 1部分收款 2已收款（内存过滤）")
    private List<Integer> receiptStatus;

    @ApiModelProperty(value = "开票状态：0未开票 1部分开票 2已开票（内存过滤）")
    private List<Integer> invoicedStatus;


    // ---------------- 5个排序字段 ----------------
    @ApiModelProperty(value = "排序字段：saleOrderDate / orderAmount / baseCurrencyOrderAmount / receiptAmount / uninvoicedAmount")
    private String sortField;

    @ApiModelProperty(value = "排序方向：asc / desc")
    private String sortOrder;

    @ApiModelProperty("组织id")
    private Long orgId;

}

