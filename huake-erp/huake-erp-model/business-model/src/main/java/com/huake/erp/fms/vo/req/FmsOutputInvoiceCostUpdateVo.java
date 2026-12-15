package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 进项发票 修改 费用信息入参对象
 *
 * @author jiangzc
 * @since 2023-08-25
 */
@Getter
@Setter
@ToString
@ApiModel("进项发票 修改 费用信息入参对象")
public class FmsOutputInvoiceCostUpdateVo {


    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("费用名称")
    private String costName;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("金额")
    private BigDecimal costAmount;

    @ApiModelProperty("税率展示名称")
    private String taxRateCnName;

    @ApiModelProperty("税率")
    private BigDecimal taxRate;

    @ApiModelProperty("税额")
    private BigDecimal taxAmount;

}
