package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 历史迁移批量废弃结果。
 *
 * @author kimi0614
 * @since 2026-09-02
 */
@Getter
@Setter
public class MigrationDiscardBatchResult {

    private int totalCount;
    private int successCount;
    private int skippedCount;
    private int failedCount;
    private List<Long> discardedBatchIds = new ArrayList<>();
    private List<Long> skippedBatchIds = new ArrayList<>();
    private List<String> failedBatchMessages = new ArrayList<>();
}
