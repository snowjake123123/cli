package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
@ApiModel("开票申请-开票行VO")
public class FmsInvoiceApplicationInvoiceCardDetailVo implements Serializable {

    @ApiModelProperty(value = "明细主键id，新增传null")
    private Long id;

    @ApiModelProperty(value = "开票明细集合（右侧表格）")
    private List<FmsInvoiceApplicationInvoiceCardItemDetailVo> invoiceItemDetailList = new ArrayList<>();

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
}
