package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 历史出库 OBD 对应的 ERP 执行业务产品行候选。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Getter
@Setter
public class MigrationOutboundLineCandidate {

    /**
     * 旧实际出库 OBD ID。
     */
    private Long sourceId;

    /**
     * 业务单据类型。
     */
    private Integer billType;

    /**
     * 业务产品行 ID。
     */
    private Long lineId;

    /**
     * 业务产品行稳定键。
     */
    private String lineKey;

    /**
     * 产品 ID。
     */
    private Long pdId;

    /**
     * SKU ID。
     */
    private Long skuPdId;

    /**
     * 冻结源单身份是否命中当前销售出库产品行：1 命中，0 未命中。
     */
    private Integer sourceTraceMatched;
}
