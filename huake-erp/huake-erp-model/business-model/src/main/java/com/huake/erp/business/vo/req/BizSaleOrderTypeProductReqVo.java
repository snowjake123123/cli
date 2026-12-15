package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 获取销售类型的产品信息
 *
 * @author heyangyang
 * @since 2026-02-03
 */

@Getter
@Setter
public class BizSaleOrderTypeProductReqVo implements Serializable {

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品类型：0-标准品、1-赠品")
    private Integer productType;

    @ApiModelProperty("产品金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "本位币金额", hidden = true)
    private BigDecimal baseCurrencyOrderAmount;
}
