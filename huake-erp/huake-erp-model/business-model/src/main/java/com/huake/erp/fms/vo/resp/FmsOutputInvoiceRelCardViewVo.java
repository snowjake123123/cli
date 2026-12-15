package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Data
@ApiModel(value = "FmsOutputInvoiceRelCardVo", description = "销项发票-开票内容")
public class FmsOutputInvoiceRelCardViewVo {

    @ApiModelProperty(value = "产品信息列表")
    private List<FmsOutputInvoiceProductVo> productList = new ArrayList<>();

    @ApiModelProperty(value = "费用信息列表")
    private List<FmsOutputInvoiceCostVo> costList = new ArrayList<>();

    @ApiModelProperty(value = "开票明细卡片列表，一个卡片下包含多条开票明细细节")
    private List<FmsOutputInvoiceInvoiceCardVo> invoiceCardList = new ArrayList<>();
}
