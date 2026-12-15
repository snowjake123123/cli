package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ERP 侧成本来源证据。
 *
 * <p>来源分片只允许通过稳定来源键关联成本，不能按数量比例推算。</p>
 */
@Getter
@Setter
public class MigrationCostEvidence {

    /**
     * 来源事实租户 ID。
     */
    private Long tenantId;

    /**
     * 来源事实组织 ID。
     */
    private Long orgId;

    private BigDecimal unitPrice;

    private BigDecimal sourceCostAmount;

    private BigDecimal documentCostAmount;

    private String currency;

    private Long modifiedBy;

    private LocalDateTime modifiedAt;
}
