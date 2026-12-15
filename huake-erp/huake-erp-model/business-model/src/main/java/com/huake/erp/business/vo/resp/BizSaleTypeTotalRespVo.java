package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("销售订单分类统计响应VO")
public class BizSaleTypeTotalRespVo {

    @ApiModelProperty(name = "销售总额")
    private BigDecimal saleTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(name = "内销总额")
    private BigDecimal domesticTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(name = "出口总额")
    private BigDecimal exportTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty(name = "订单总数")
    private Integer orderNum = 0;

    @ApiModelProperty(name = "内销总数")
    private Integer domesticNum = 0;

    @ApiModelProperty(name = "出口总数")
    private Integer exportNum = 0;

}
