package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;

import java.util.Set;

/**
 * ERP 历史迁移来源阶段适配器。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
public interface MigrationSourceStageAdapter {

    /**
     * 获取适配器处理的来源阶段。
     *
     * @return 来源阶段
     */
    MigrationSourceKind sourceKind();

    /**
     * 获取适配器支持的旧关系单据类型。
     *
     * @return 固定单据类型集合
     */
    Set<Integer> supportedBillTypes();

    /**
     * 对当前组织执行只读来源预演，不创建批次或调用 WMS。
     *
     * @param context 来源扫描上下文
     * @return 阶段预演结果
     */
    MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context);
}

