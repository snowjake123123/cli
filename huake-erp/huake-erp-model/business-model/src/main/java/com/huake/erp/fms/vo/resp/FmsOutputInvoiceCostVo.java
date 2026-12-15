package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Data
@ApiModel(value = "FmsOutputInvoiceCostVo", description = "销项发票-费用信息")
public class FmsOutputInvoiceCostVo {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "费用id")
    private Long costId;

    @ApiModelProperty(value = "费用名称")
    private String costName;

    @ApiModelProperty(value = "费用英文名称")
    private String costEnName;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty(value = "币种id")
    private Long currencyId;

    @ApiModelProperty(value = "币种名称")
    private String currencyName;

    @ApiModelProperty(value = "费用本位币金额")
    private BigDecimal costBaseCurrencyAmount;

    @ApiModelProperty(value = "默认税率id")
    private Long defaultBaseDataId;

    @ApiModelProperty(value = "默认税率")
    private BigDecimal defaultTaxRate;

    @ApiModelProperty(value = "默认税率")
    private String defaultTaxRateCnName;

    @ApiModelProperty(value = "排序")
    private Integer sort;
}
