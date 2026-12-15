package com.huake.erp.wms.service.inv;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * WMS 库存余额汇总（期初成本设置页面使用）
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Setter
@Getter
public class WmsBalanceSummary {

    /**
     * 现存库存数量
     */
    private BigDecimal invCount = BigDecimal.ZERO;

    /**
     * 可用库存数量
     */
    private BigDecimal avlCount = BigDecimal.ZERO;

    /**
     * 占用数量（未分配占用 + 已分配未拣 + 已拣待发）
     */
    private BigDecimal occupiedQty = BigDecimal.ZERO;
}
