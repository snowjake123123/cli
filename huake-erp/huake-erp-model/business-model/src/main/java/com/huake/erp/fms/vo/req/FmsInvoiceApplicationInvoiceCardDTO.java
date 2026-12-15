package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import javax.validation.Valid;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Data
@ApiModel("开票明细卡片")
public class FmsInvoiceApplicationInvoiceCardDTO implements Serializable {

    @ApiModelProperty(value = "明细主键id，新增传null")
    private Long id;

    @ApiModelProperty(value = "空行数量")
    private Integer emptySize;

    @ApiModelProperty(value = "金额合计")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "税额合计")
    private BigDecimal totalTaxAmount;

    @ApiModelProperty(value = "价税合计")
    private BigDecimal totalPriceTaxAmount;

    @Valid
    @ApiModelProperty(value = "开票明细细节")
    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDTO.invoiceItemDetailList}")
    private List<FmsInvoiceApplicationInvoiceCardDetailDTO> invoiceItemDetailList;

    @ApiModelProperty(value = "排序")
    private Integer sort;

}
