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
@ApiModel(value = "FmsInputInvoiceCostVo", description = "进项发票-费用信息")
public class FmsInputInvoiceCostVo {

    @ApiModelProperty("费用id")
    private Long costId;

    @ApiModelProperty("费用名称")
    private String costName;

    @ApiModelProperty("费用英文名称")
    private String costEnName;

    @ApiModelProperty("费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty("币种id")
    private Long currencyId;

    @ApiModelProperty("币种名称")
    private String currencyName;

    @ApiModelProperty("费用本位币金额")
    private BigDecimal costBaseCurrencyAmount;

    @ApiModelProperty("排序")
    private Integer sort;
}
