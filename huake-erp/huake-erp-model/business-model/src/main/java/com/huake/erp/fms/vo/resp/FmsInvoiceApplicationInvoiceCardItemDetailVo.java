package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
@ApiModel("开票申请-开票明细VO")
public class FmsInvoiceApplicationInvoiceCardItemDetailVo implements Serializable {

    @ApiModelProperty(value = "明细主键id，新增传null")
    private Long id;

    @ApiModelProperty(value = "项目名称")
    private String invoiceItemName;

    @ApiModelProperty(value = "开票单位")
    private String invoiceUnit;

    @ApiModelProperty(value = "开票数量")
    private BigDecimal invoiceCount;

    @ApiModelProperty(value = "开票单价")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty(value = "开票单价（保留两位小数）")
    private BigDecimal invoiceUnitPricePointTwo;

    @ApiModelProperty("单价是否手动修改")
    private Integer isManualPrice;

    @ApiModelProperty(value = "税率id")
    private Long baseDataId;

    @ApiModelProperty(value = "税率")
    private BigDecimal taxRate;

    @ApiModelProperty(value = "税率")
    private String taxRateCnName;

    @ApiModelProperty(value = "税额")
    private BigDecimal taxAmount;

    @ApiModelProperty(value = "价税合计")
    private BigDecimal totalPriceTax;

    @ApiModelProperty(value = "不含税金额")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "排序")
    private Integer sort;
}
