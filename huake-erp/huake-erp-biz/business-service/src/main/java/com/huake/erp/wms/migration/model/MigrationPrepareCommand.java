package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.migration.enums.MigrationPrepareMode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ERP 历史迁移准备命令。
 *
 * @param migrationType                   迁移类型，正向历史迁移使用 0 到 3
 * @param releaseId                       关联发布 ID
 * @param cutoverId                       生产切点 ID
 * @param initializationNo                ERP 历史批次初始化编号
 * @param initializationBusinessDate      历史初始化业务日期
 * @param sourceCutoffAt                  来源停写切点
 * @param sourceSnapshotRef               ERP 备份或只读快照引用
 * @param sourceSchemaVersion             ERP 来源 DTO 和适配器版本
 * @param legacyBatchInitializationDigest 历史系统批次初始化结果摘要
 * @param operatorId                      发起操作人 ID
 * @param reviewerId                      复核人 ID
 * @param ticketNo                        发布或迁移工单号
 * @param reasonRemark                    迁移原因和人工说明
 * @param prepareMode                     准备模式
 */
public record MigrationPrepareCommand(
        Integer migrationType,
        String releaseId,
        String cutoverId,
        String initializationNo,
        LocalDate initializationBusinessDate,
        LocalDateTime sourceCutoffAt,
        String sourceSnapshotRef,
        String sourceSchemaVersion,
        String legacyBatchInitializationDigest,
        Long operatorId,
        Long reviewerId,
        String ticketNo,
        String reasonRemark,
        MigrationPrepareMode prepareMode) {
}

