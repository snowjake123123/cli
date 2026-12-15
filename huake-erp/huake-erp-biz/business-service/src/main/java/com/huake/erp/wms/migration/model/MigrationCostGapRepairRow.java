package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 迁移专项成本缺口修复行（TX-175）：继承成本终态物化行，补充系统批次号，
 * 使公共层扣减回写与专项层补建都能携带批次。
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@Getter
@Setter
public class MigrationCostGapRepairRow extends MigrationCostStateRow {

    /**
     * 系统批次号：公共层行为其自身批次（回写保持不变），专项层行为归属批次。
     */
    private String systemBatchNo;
}
