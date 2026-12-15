package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-29
 */
@Data
@ApiModel(value = "FmsInputInvoiceItemVo", description = "进项发票-开票明细细节")
public class FmsInputInvoiceItemVo {

    @ApiModelProperty("开票项目名称")
    private String invoiceItemName;

    @ApiModelProperty("开票单位")
    private String invoiceUnit;

    @ApiModelProperty("开票数量")
    private BigDecimal invoiceCount;

    @ApiModelProperty("开票单价")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty("单价是否手动修改")
    private Integer isManualPrice;

    @ApiModelProperty("开票单价(两位小数)")
    private BigDecimal invoiceUnitPricePointTwo;

    @ApiModelProperty("税率id")
    private Long baseDataId;

    @ApiModelProperty("税率")
    private BigDecimal taxRate;

    @ApiModelProperty("税率名称")
    private String taxRateCnName;

    @ApiModelProperty("税额")
    private BigDecimal taxAmount;

    @ApiModelProperty("价税合计")
    private BigDecimal totalPriceTax;

    @ApiModelProperty("不含税金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("排序")
    private Integer sort;
}
