package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * ERP 历史库存来源实际引用的租户组织范围。
 *
 * @author kimi0614
 * @since 2026-09-01
 */
@Getter
@Setter
public class MigrationScopeRecord {
    /**
     * 租户 ID。
     */
    private Long tenantId;
    /**
     * 组织 ID。
     */
    private Long orgId;
}
