package com.huake.erp.fms.vo.resp;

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
public class FmsInvoiceApplicationSourceExpensePrintVo {

    @ApiModelProperty(value = "费用名称")
    private String costName;

    @ApiModelProperty("基础资料费用英文名称")
    private String costEnName;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty(value = "币种名称")
    private String currencyName;

    @ApiModelProperty(value = "费用本位币金额")
    private BigDecimal costBaseCurrencyAmount;

}
