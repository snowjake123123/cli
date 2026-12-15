package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

/**
 * ERP 历史迁移生产来源范围。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
public class MigrationSourceScope {

    /**
     * 来源阶段编码。
     */
    private String sourceKind;

    /**
     * 旧关系单据类型。
     */
    private Integer billType;

    /**
     * 当前范围内的来源根数量。
     */
    private Long recordCount;
}

