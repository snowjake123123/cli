package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
@ApiModel("源单卡片-费用详情VO")
public class FmsInvoiceApplicationSourceExpenseDetailVo {

    @ApiModelProperty(value = "明细主键id，新增传null")
    private Long id;

    @ApiModelProperty(value = "费用id")
    private Long costId;

    @ApiModelProperty(value = "费用名称")
    private String costName;

    @ApiModelProperty("基础资料费用英文名称")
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
