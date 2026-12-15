package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-02-08
 */
@Getter
@Setter
public class BizSaleOrderProductCountResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -6896314921915074995L;

    @ApiModelProperty("订单总金额")
    private BigDecimal orderCurrencyAmount;

    @ApiModelProperty("订单产品数量")
    private BigDecimal orderAllProductCount;

    private List<HitProductInfo> hitProduct;


    @Getter
    @Setter
    public static class HitProductInfo implements Serializable {
        @Serial
        private static final long serialVersionUID = -1732696633408129858L;

        private Long orderId;

        @ApiModelProperty("命中的产品总额")
        private BigDecimal hitProductCurrencyAmount;

        @ApiModelProperty("命中的产品数量")
        private BigDecimal hitProductCount;
    }
}
