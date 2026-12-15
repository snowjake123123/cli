package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-03
 */
@Data
@ApiModel("源单卡片-原始订单费用")
public class FmsInvoiceApplicationSourceFeeDTO implements Serializable {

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

    @ApiModelProperty(value = "排序")
    private Integer sort;
}
