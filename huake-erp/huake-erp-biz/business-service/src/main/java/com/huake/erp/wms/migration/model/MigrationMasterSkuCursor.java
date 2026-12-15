package com.huake.erp.wms.migration.model;

/**
 * MASTER_SKU 来源扫描的租户、组织和 SKU 复合游标。
 *
 * @param tenantId 租户 ID
 * @param orgId    组织 ID
 * @param skuPdId  SKU 产品 ID
 * @author kimi0614
 * @since 2026-09-16
 */
public record MigrationMasterSkuCursor(Long tenantId, Long orgId, Long skuPdId) {

    /**
     * 空游标编码。
     */
    public static final String ZERO = "0:0:0";

    /**
     * 从来源分片游标编码解析复合游标。
     *
     * @param value 游标编码
     * @return 复合游标
     */
    public static MigrationMasterSkuCursor parse(String value) {
        if (value == null || value.isBlank() || "0".equals(value)) {
            return new MigrationMasterSkuCursor(0L, 0L, 0L);
        }
        String[] parts = value.split(":", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("MASTER_SKU_CURSOR_INVALID:" + value);
        }
        return new MigrationMasterSkuCursor(Long.valueOf(parts[0]), Long.valueOf(parts[1]),
                Long.valueOf(parts[2]));
    }

    /**
     * 编码复合游标。
     *
     * @return 稳定游标编码
     */
    @Override
    public String toString() {
        return tenantId + ":" + orgId + ":" + skuPdId;
    }
}
