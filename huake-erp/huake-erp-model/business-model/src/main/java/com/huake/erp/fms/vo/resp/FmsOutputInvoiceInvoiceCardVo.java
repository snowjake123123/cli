package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-11
 */

@Data
@ApiModel(value = "FmsOutputInvoiceCardVo", description = "销项发票-开票明细卡片")
public class FmsOutputInvoiceInvoiceCardVo {


    @ApiModelProperty(value = "空行数量")
    private Integer emptySize;

    @ApiModelProperty(value = "金额合计")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "税额合计")
    private BigDecimal totalTaxAmount;

    @ApiModelProperty(value = "价税合计")
    private BigDecimal totalPriceTaxAmount;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "开票明细细节列表")
    private List<FmsOutputInvoiceItemVo> invoiceItemDetailList = new ArrayList<>();
}
