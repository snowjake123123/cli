package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Data
@ApiModel("开票明细行（右侧独立开票项目）")
public class FmsInvoiceApplicationInvoiceCardDetailDTO implements Serializable {

    @ApiModelProperty(value = "明细主键id，新增传null")
    private Long id;

    @ApiModelProperty(value = "项目名称")
    private String invoiceItemName;

    @ApiModelProperty(value = "开票单位")
    private String invoiceUnit;

    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDetailDTO.invoiceCount}")
    @ApiModelProperty(value = "开票数量", required = true)
    private BigDecimal invoiceCount;

    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDetailDTO.invoiceUnitPrice}")
    @ApiModelProperty(value = "开票单价", required = true)
    private BigDecimal invoiceUnitPrice;

    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDetailDTO.invoiceUnitPrice}")
    @ApiModelProperty(value = "开票单价(两位小数)", required = true)
    private BigDecimal invoiceUnitPricePointTwo;

    @ApiModelProperty("单价是否手动修改")
    @TableField("is_manual_price")
    private Integer isManualPrice;

    @ApiModelProperty(value = "税率id", required = true)
    private Long baseDataId;

    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDetailDTO.taxRate}")
    @ApiModelProperty(value = "税率", required = true)
    private BigDecimal taxRate;

    @ApiModelProperty(value = "税率名称", required = true)
    private String taxRateCnName;

    @ApiModelProperty(value = "税额")
    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDetailDTO.taxAmount}")
    private BigDecimal taxAmount;

    @ApiModelProperty(value = "价税合计")
    @NotNull(message = "{NotNull.FmsInvoiceApplicationInvoiceCardDetailDTO.totalPriceTax}")
    private BigDecimal totalPriceTax;

    @ApiModelProperty(value = "不含税金额")
    private BigDecimal totalAmount;

    @ApiModelProperty(value = "排序")
    private Integer sort;

}
