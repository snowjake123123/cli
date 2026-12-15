package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-10-31
 */
@Getter
@Setter
@ToString
public class BizProductionInfosForSaleProfitDTO {
    @ApiModelProperty(value = "生产任务单id")
    private Long id;

    @ApiModelProperty(value = "销售订单id")
    private Long saleId;

    @ApiModelProperty(value = "生产任务单订单号")
    private String orderCode;

    @ApiModelProperty(value = "生产任务单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "制单人")
    private String preparedName;
    private Long preparedBy;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;
}
