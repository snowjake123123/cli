package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.api.dto.migration.MigrationReconcileRespDto;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP 对账受理及本地落库摘要。
 */
@Getter
@Setter
public class MigrationReconcileResponse {

    private MigrationReconcileRespDto remote;

    private LocalDateTime persistedAt;

    private Long persistedDifferenceCount;
}

