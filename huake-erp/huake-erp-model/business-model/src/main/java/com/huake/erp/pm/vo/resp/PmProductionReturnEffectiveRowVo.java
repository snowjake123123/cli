package com.huake.erp.pm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 退料有效占用量按来源物料行 + 批次聚合的内部查询行。
 *
 * <p>仅供退料链路一次性批量加载“审批中 + 已完成”占用量使用，不对外下发。</p>
 *
 * @author kimi0614
 * @since 2026-08-28
 */
@Setter
@Getter
public class PmProductionReturnEffectiveRowVo {

    /**
     * 来源物料行 ID。
     */
    private Long sourceMaterialLineId;

    /**
     * 产品 ID。
     */
    private Long pdId;

    /**
     * SKU ID。
     */
    private Long skuPdId;

    /**
     * WMS 可退来源批次稳定键。
     */
    private String sourceReturnableBatchKey;

    /**
     * 该来源物料行 + 批次的占用量合计。
     */
    private BigDecimal count;
}
