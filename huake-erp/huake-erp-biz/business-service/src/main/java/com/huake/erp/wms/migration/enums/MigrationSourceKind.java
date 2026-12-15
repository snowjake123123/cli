package com.huake.erp.wms.migration.enums;

/**
 * ERP 历史迁移来源阶段。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
public enum MigrationSourceKind {

    /**
     * SKU 主数据快照。
     */
    MASTER_SKU,

    /**
     * 仓库主数据快照。
     */
    MASTER_WAREHOUSE,

    /**
     * 仓位主数据快照。
     */
    MASTER_POSITION,

    /**
     * ERP 历史系统批次初始化来源。
     */
    BATCH_INITIALIZATION,

    /**
     * 旧库存入库来源。
     */
    LEGACY_INBOUND,

    /**
     * 旧库存余额。
     */
    LEGACY_BALANCE,

    /**
     * 旧冻结及释放动作。
     */
    LEGACY_FREEZE_RELEASE,

    /**
     * 旧库存绑定动作。
     */
    LEGACY_BIND,

    /**
     * 旧出库动作。
     */
    LEGACY_OUTBOUND,

    /**
     * 旧拣货事实。
     */
    LEGACY_PICKING,

    /**
     * 未完结单据。
     */
    OPEN_DOCUMENT,

    /**
     * 历史在途。
     */
    IN_TRANSIT,

    /**
     * 历史货权归属。
     */
    OWNERSHIP
}

