package com.huake.erp.wms.vo.resp.cal;

import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 销售订单库存单价计算数量入参
 *
 * @author kimi
 * @since 2024-04-12
 **/
@Data
@ApiModel(value = "WmsInvCalSalePdVo", description = "销售订单库存单价计算数量入参")
public class WmsInvCalSalePdVo {

    @Serial
    private static final long serialVersionUID = 7541366783707854750L;
    private Long orderId;
    private Long skuPdId;
    private BigDecimal specialCount = BigDecimal.ZERO;
    private BigDecimal invCount = BigDecimal.ZERO;
}

