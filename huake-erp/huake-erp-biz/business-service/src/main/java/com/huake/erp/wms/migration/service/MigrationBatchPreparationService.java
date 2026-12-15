package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.system.service.SysWarehousePositionBarcodeService;
import com.huake.erp.wms.migration.dao.MigrationMasterDataMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.model.MigrationMasterDataRepairCandidate;
import com.huake.erp.wms.migration.model.MigrationPrepareCommand;
import com.huake.erp.wms.migration.model.MigrationPrepareResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ERP 历史迁移批次准备服务。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Slf4j
@Service
public class MigrationBatchPreparationService {

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private MigrationDigestService migrationDigestService;

    @Resource
    private MigrationMasterDataRepairService masterDataRepairService;

    @Resource
    private SysWarehousePositionBarcodeService warehousePositionBarcodeService;

    @Resource
    private MigrationMasterDataMapper migrationMasterDataMapper;

    /**
     * 先领取全局幂等迁移批次，再补齐全局迁移所需主数据并同步 WMS。
     *
     * @param command 迁移准备命令
     * @return ERP 迁移批次
     */
    public MigrationPrepareResult prepare(MigrationPrepareCommand command) {
        validate(command);
        String operationId = buildPrecheckOperationId(command);
        log.info("开始准备历史迁移批次，operationId={}，migrationType={}", operationId, command.migrationType());
        // 先创建全局幂等控制行，避免相同 operationId 在重型主数据同步前重复执行。
        WmsMigrationBatch existing = migrationBatchMapper.selectGlobalByPrecheckOperationId(operationId);
        MigrationPrepareCommand effectiveCommand = reuseStoredTechnicalTimes(command, existing);
        if (existing != null) {
            if (isBlocked(existing)) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            log.info("复用或等待历史迁移准备批次，batchId={}，operationId={}，sourceStatus={}",
                    existing.getId(), operationId, existing.getSourceStatus());
            return new MigrationPrepareResult(existing, true);
        }
        WmsMigrationBatch batch = buildBatch(effectiveCommand, operationId);
        if (migrationBatchMapper.insertGlobal(batch) != 1) {
            WmsMigrationBatch concurrent = migrationBatchMapper.selectGlobalByPrecheckOperationId(operationId);
            if (concurrent != null && !isBlocked(concurrent)) {
                return new MigrationPrepareResult(concurrent, true);
            }
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }

        try {
            // 1. 条码补齐在独立本地事务中先提交。失败时不修复主数据、不远程同步。
            // 重试只补缺失对象，已生成条码保持不变。
            log.info("历史迁移条码补齐开始，operationId={}", operationId);
            BaseResult<?> barcodeResult = warehousePositionBarcodeService.backfillBarcodes();
            if (barcodeResult == null || !barcodeResult.isSuccess()) {
                throw new ServiceException(new ErrorCodeModel(
                        barcodeResult == null ? 500 : barcodeResult.getCode(),
                        barcodeResult == null ? "历史迁移仓库或仓位条码补齐响应为空" : barcodeResult.getMsg()));
            }
            long warehouseBarcodeMismatch = migrationMasterDataMapper.countMasterWarehouseBarcodeMismatches();
            long positionBarcodeMismatch = migrationMasterDataMapper.countMasterPositionBarcodeMismatches();
            if (warehouseBarcodeMismatch > 0 || positionBarcodeMismatch > 0) {
                throw new ServiceException(new ErrorCodeModel(400,
                        "历史迁移仓库或仓位条码初始化未闭合，禁止创建迁移批次"));
            }
            log.info("历史迁移条码补齐完成，operationId={}，warehouseMismatch={}，positionMismatch={}",
                    operationId, warehouseBarcodeMismatch, positionBarcodeMismatch);

            // 2. 主数据修复由独立本地事务先提交，修复 ERP 侧缺失的 SKU、产品和库存设置。
            log.info("历史迁移主数据修复开始，operationId={}", operationId);
            List<MigrationMasterDataRepairCandidate> candidates = masterDataRepairService.repair();
            log.info("历史迁移主数据修复完成，operationId={}，candidateCount={}", operationId, candidates.size());
            // 注意：此处不再向 WMS 直写 SKU 快照。快照必须由 WMS 执行期 SNAPSHOT_SKU 检查点
            // 从 MASTER_SKU 来源分片回放生成，并同时登记 migration_detail/object_map；
            // prepare 直写快照会因缺少迁移来源映射触发执行期完整性卫兵
            // （“SKU 快照已存在但缺少迁移来源映射”），属于两条路径的契约冲突。

            // 3. 控制行已在重型流程前落库，成功后直接返回本次持有的批次。
            log.info("创建历史迁移准备批次: batchId={}, operationId={}, migrationType={}",
                    batch.getId(), operationId, command.migrationType());
            return new MigrationPrepareResult(batch, false);
        } catch (RuntimeException exception) {
            markPrepareFailed(batch, exception);
            throw exception;
        }
    }

    private boolean isBlocked(WmsMigrationBatch batch) {
        return Integer.valueOf(4).equals(batch.getSourceStatus())
                || Integer.valueOf(5).equals(batch.getSourceStatus());
    }

    private void markPrepareFailed(WmsMigrationBatch batch, RuntimeException exception) {
        batch.setSourceStatus(4);
        batch.setRetryableFlag(0);
        batch.setLastErrorCode("MIGRATION_PREPARE_BLOCKED");
        String message = exception.getMessage();
        batch.setLastErrorMessage(message == null ? exception.getClass().getSimpleName()
                : message.substring(0, Math.min(500, message.length())));
        batch.setUpdateTime(LocalDateTime.now());
        migrationBatchMapper.updateById(batch);
        log.error("历史迁移准备失败，批次已阻断，batchId={}，operationId={}",
                batch.getId(), batch.getPrecheckOperationId(), exception);
    }

    private WmsMigrationBatch buildBatch(MigrationPrepareCommand command, String operationId) {
        LocalDateTime now = LocalDateTime.now();
        WmsMigrationBatch batch = new WmsMigrationBatch();
        batch.setId(IdWorker.getId());
        batch.setMigrationType(command.migrationType());
        batch.setPrepareMode(command.prepareMode());
        batch.setReleaseId(command.releaseId());
        batch.setCutoverId(command.cutoverId());
        batch.setInitializationBusinessDate(command.initializationBusinessDate());
        batch.setLegacyBatchInitializationDigest(command.legacyBatchInitializationDigest());
        batch.setOperatorId(command.operatorId());
        batch.setReviewerId(command.reviewerId());
        batch.setTicketNo(command.ticketNo());
        batch.setReasonRemark(command.reasonRemark());
        batch.setPrecheckOperationId(operationId);
        // precheck 请求摘要和原报文由 MigrationWmsGateway 在远程调用前固化。
        batch.setPrecheckRequestDigest("");
        batch.setPrecheckRequestPayload("");
        batch.setInitializationNo(command.initializationNo());
        batch.setSourceCutoffAt(command.sourceCutoffAt());
        batch.setSourceSnapshotRef(command.sourceSnapshotRef());
        batch.setSourceSchemaVersion(command.sourceSchemaVersion());
        batch.setSourceFragmentCount(0L);
        batch.setSourceStatus(0);
        batch.setOrchestrationStatus(0);
        batch.setRetryableFlag(0);
        batch.setAttemptNo(0);
        batch.setWmsMigrationBatchId(0L);
        batch.setDeleteFlag(0);
        batch.setVersion(0L);
        batch.setCreateBy(command.operatorId());
        batch.setUpdateBy(command.operatorId());
        batch.setCreateTime(now);
        batch.setUpdateTime(now);
        batch.setOrgId(0L);
        batch.setTenantId(0L);
        return batch;
    }

    private String buildPrecheckOperationId(MigrationPrepareCommand command) {
        Map<String, Object> identity = new LinkedHashMap<>();
        identity.put("migrationType", command.migrationType());
        identity.put("releaseId", command.releaseId());
        identity.put("cutoverId", command.cutoverId());
        identity.put("initializationNo", command.initializationNo());
        identity.put("sourceSnapshotRef", command.sourceSnapshotRef());
        identity.put("sourceSchemaVersion", command.sourceSchemaVersion());
        identity.put("legacyBatchInitializationDigest", command.legacyBatchInitializationDigest());
        identity.put("operatorId", command.operatorId());
        identity.put("reviewerId", command.reviewerId());
        identity.put("ticketNo", command.ticketNo());
        identity.put("reasonRemark", command.reasonRemark());
        return migrationDigestService.stableOperationId("MIG-PRE", identity);
    }

    /**
     * 对同一业务身份复用批次时恢复首次生成的动态技术时间，保证摘要稳定。
     *
     * @param command  当前请求命令
     * @param existing 已存在的迁移批次
     * @return 用首次时间字段补齐后的命令
     */
    private MigrationPrepareCommand reuseStoredTechnicalTimes(MigrationPrepareCommand command,
                                                              WmsMigrationBatch existing) {
        if (existing == null) {
            return command;
        }
        return new MigrationPrepareCommand(command.migrationType(), command.releaseId(), command.cutoverId(),
                command.initializationNo(),
                existing.getInitializationBusinessDate() == null
                        ? command.initializationBusinessDate() : existing.getInitializationBusinessDate(),
                existing.getSourceCutoffAt() == null ? command.sourceCutoffAt() : existing.getSourceCutoffAt(),
                command.sourceSnapshotRef(), command.sourceSchemaVersion(), command.legacyBatchInitializationDigest(),
                command.operatorId(), command.reviewerId(), command.ticketNo(), command.reasonRemark(),
                command.prepareMode());
    }

    private void validate(MigrationPrepareCommand command) {
        if (command == null
                || command.migrationType() == null || command.migrationType() < 0
                || command.migrationType() > 3 || isBlank(command.releaseId())
                || isBlank(command.cutoverId()) || isBlank(command.initializationNo())
                || command.sourceCutoffAt() == null || isBlank(command.sourceSnapshotRef())
                || isBlank(command.sourceSchemaVersion()) || isBlank(command.legacyBatchInitializationDigest())
                || !JHLongUtil.isNotNullOrZero(command.operatorId())
                || !JHLongUtil.isNotNullOrZero(command.reviewerId()) || isBlank(command.ticketNo())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (Objects.equals(command.operatorId(), command.reviewerId())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        if (command.prepareMode() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
