package com.huake.erp.business.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-02-08
 */
@Getter
@Setter
public class BizSaleOrderProductCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3236256677264654863L;

    private Long orderId;

    private BigDecimal orderCurrencyAmount;

    private BigDecimal productCount;
}
