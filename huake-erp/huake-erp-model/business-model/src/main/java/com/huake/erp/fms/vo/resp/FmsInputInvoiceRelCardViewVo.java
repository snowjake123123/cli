package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-29
 */
@Data
@ApiModel(value = "FmsInputInvoiceRelCardViewVo", description = "进项发票-开票内容")
public class FmsInputInvoiceRelCardViewVo {

    @ApiModelProperty(value = "费用并入产品（0‑否 1‑是）")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1‑按数量比例 2‑按金额比例）")
    private Integer allocationRule;

    @ApiModelProperty(value = "产品信息列表")
    private List<FmsInputInvoiceProductVo> productItemList = new ArrayList<>();

    @ApiModelProperty(value = "费用信息列表")
    private List<FmsInputInvoiceCostVo> sourceFeeList = new ArrayList<>();

    @ApiModelProperty(value = "开票明细卡片列表，一个卡片下包含多条开票明细细节")
    private List<FmsInputInvoiceInvoiceCardVo> invoiceCardList = new ArrayList<>();
}
