package com.huake.erp.wms.vo.resp.cal;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存单价返参
 *
 * @author kimi
 * @since 2024-04-12
 **/
@Data
@ApiModel(value = "WmsInvUnitPriceCalVo", description = "库存单价返参")
@NoArgsConstructor
public class WmsInvUnitPriceCalVo {

    @Serial
    private static final long serialVersionUID = 7541366783707854750L;
    private Long skuPdId;
    private BigDecimal count;

    @ApiModelProperty("先进先出单价")
    private BigDecimal unitPriceFIFO;

    @ApiModelProperty("移动加权平均单价")
    private BigDecimal unitPriceMWAM;
}

