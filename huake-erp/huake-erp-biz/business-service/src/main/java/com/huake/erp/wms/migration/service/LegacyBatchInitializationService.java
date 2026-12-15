package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.wms.migration.dao.LegacyBatchInitializationMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import com.huake.erp.wms.migration.model.LegacyBatchDetailWriteRow;
import com.huake.erp.wms.migration.model.LegacyBatchInitializationCandidate;
import com.huake.erp.wms.migration.model.LegacyBatchInitializationPlan;
import com.huake.erp.wms.migration.model.LegacyBatchWriteBackRow;
import com.huake.erp.wms.migration.model.LegacySystemBatchWriteRow;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ERP 历史系统批次生成、业务字段回填和封存服务。
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LegacyBatchInitializationService {

    private static final String GLOBAL_INITIALIZATION_LOCK = "wms:migration:legacy-batch-initialization";

    private static final int DEFAULT_WRITE_BATCH_SIZE = 100;
    private static final int SYSTEM_BATCH_INSERT_RETRIES = 3;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");
    private static final String PUBLIC_STOCK_MARK = "—";

    private final WmsMigrationBatchMapper batchMapper;
    private final LegacyBatchInitializationMapper initializationMapper;
    private final MigrationDigestService digestService;
    private final LegacyInheritedBatchService inheritedBatchService;
    private final LegacyBatchInitializationTransactionService transactionService;

    /**
     * 历史批次批量写入大小，必须在数据库 max_allowed_packet 和锁等待可接受范围内调整。
     */
    @Value("${wms.migration.legacy-batch.write-batch-size:100}")
    private int writeBatchSize;

    /**
     * 为迁移批次生成并封存历史系统批次。
     *
     * @param batchId    ERP 迁移批次 ID
     * @param operatorId 操作人 ID
     * @return 本次封存的历史系统批次数量
     */
    public int initialize(Long batchId, Long operatorId) {
        return initialize(batchId, operatorId, MigrationPrepareMode.FULL);
    }

    /**
     * 为迁移批次生成并封存历史系统批次。
     *
     * @param batchId     ERP 迁移批次 ID
     * @param operatorId  操作人 ID
     * @param prepareMode 准备模式
     * @return 本次封存的历史系统批次数量
     */
    public int initialize(Long batchId, Long operatorId, MigrationPrepareMode prepareMode) {
        if (!RedissonUtil.tryLock(GLOBAL_INITIALIZATION_LOCK, 0, java.util.concurrent.TimeUnit.SECONDS)) {
            throw new IllegalStateException("LEGACY_BATCH_INITIALIZATION_ALREADY_ACTIVE");
        }
        try {
            return initializeUnderGlobalLock(batchId, operatorId, prepareMode);
        } finally {
            RedissonUtil.unlock(GLOBAL_INITIALIZATION_LOCK);
        }
    }

    private int initializeUnderGlobalLock(Long batchId, Long operatorId, MigrationPrepareMode prepareMode) {
        long startedAt = System.currentTimeMillis();
        int effectiveWriteBatchSize = normalizeWriteBatchSize();
        Integer initializationLimit = resolveInitializationLimit(prepareMode);
        transactionService.claim(batchId);
        WmsMigrationBatch batch = requireBatch(batchId);
        log.info("历史系统批次初始化开始，batchId={}，initializationNo={}，writeBatchSize={}",
                batchId, batch.getInitializationNo(), effectiveWriteBatchSize);
        long stageStartedAt = System.currentTimeMillis();
        List<String> sealedParts = initializationMapper.selectSealedDigestParts(batch.getInitializationNo());
        if (!sealedParts.isEmpty()) {
            updateBatchDigest(batch, sealedParts, operatorId);
            log.info("历史系统批次已封存，复用摘要完成，batchId={}，partCount={}，elapsedMs={}",
                    batchId, sealedParts.size(), System.currentTimeMillis() - stageStartedAt);
            return sealedParts.size();
        }
        stageStartedAt = System.currentTimeMillis();
        List<LegacyBatchInitializationCandidate> candidates = initializationMapper.selectNewBatchCandidates(
                batch.getSourceCutoffAt(), batch.getInitializationBusinessDate(), initializationLimit);
        log.info("历史系统批次候选查询完成，batchId={}，candidateCount={}，elapsedMs={}",
                batchId, candidates.size(), System.currentTimeMillis() - stageStartedAt);
        candidates = normalizeCandidates(candidates);
        validateCandidates(candidates);

        // 1. 按入库单和 SKU 建立父批次，并按冻结排序分配每日流水。
        LegacyBatchInitializationPlan plan = buildPlan(batch, candidates, operatorId);
        stageStartedAt = System.currentTimeMillis();
        List<LegacyBatchDetailWriteRow> inheritedDetails = inheritedBatchService.build(
                new MigrationSourceScanContext(batch.getSourceCutoffAt()),
                batch.getInitializationNo(), plan.details(), operatorId, initializationLimit);
        log.info("继承型历史系统批次构建完成，batchId={}，rootCount={}，detailCount={}，elapsedMs={}",
                batchId, plan.batches().size(), inheritedDetails.size(), System.currentTimeMillis() - stageStartedAt);
        List<LegacyBatchDetailWriteRow> allDetails = new ArrayList<>(plan.details());
        allDetails.addAll(inheritedDetails);
        if (!plan.batches().isEmpty()) {
            // 按唯一键前缀固定写入顺序，避免不同重试/并发事务以不同顺序竞争唯一索引页。
            plan.batches().sort(Comparator.comparing(LegacySystemBatchWriteRow::getTenantId)
                    .thenComparing(LegacySystemBatchWriteRow::getOrgId)
                    .thenComparing(LegacySystemBatchWriteRow::getSystemBatchNo));
            insertSystemBatchesInChunks(batchId, plan.batches(), startedAt, effectiveWriteBatchSize);
        }
        if (!allDetails.isEmpty()) {
            allDetails.sort(Comparator.comparing(LegacyBatchDetailWriteRow::getTenantId)
                    .thenComparing(LegacyBatchDetailWriteRow::getOrgId)
                    .thenComparing(LegacyBatchDetailWriteRow::getInitializationNo)
                    .thenComparing(LegacyBatchDetailWriteRow::getOldIbdId)
                    .thenComparing(LegacyBatchDetailWriteRow::getSourceLineId)
                    .thenComparing(LegacyBatchDetailWriteRow::getSourceSubKey));
            insertBatchDetailsInChunks(batchId, allDetails, startedAt, effectiveWriteBatchSize);
        }

        // 2. 回填普通入库产品和仓位字段；本轮回填为权威值，直接覆盖旧批次残留
        //    （discard 只清迁移表、不清业务表上的历史回写值），闭合检查仍兜底并发竞争。
        stageStartedAt = System.currentTimeMillis();
        writeBackBusinessBatches(batchId, batch.getInitializationNo());
        log.info("历史系统批次业务字段回填完成，batchId={}，elapsedMs={}",
                batchId, System.currentTimeMillis() - stageStartedAt);
        stageStartedAt = System.currentTimeMillis();
        long writeBackMismatchCount = initializationMapper.countWriteBackMismatches(batch.getInitializationNo());
        log.info("历史系统批次回填闭合检查完成，batchId={}，mismatchCount={}，elapsedMs={}",
                batchId, writeBackMismatchCount, System.currentTimeMillis() - stageStartedAt);
        if (writeBackMismatchCount > 0) {
            throw new IllegalStateException("LEGACY_BATCH_WRITEBACK_CONFLICT:" + writeBackMismatchCount);
        }
        stageStartedAt = System.currentTimeMillis();
        transactionService.verifyAndSeal(batchId, batch.getInitializationNo());
        log.info("历史系统批次明细状态推进完成，batchId={}，elapsedMs={}",
                batchId, System.currentTimeMillis() - stageStartedAt);

        // 3. 封存后计算不可变摘要，来源分片阶段只能读取该结果。
        stageStartedAt = System.currentTimeMillis();
        List<String> parts = initializationMapper.selectSealedDigestParts(batch.getInitializationNo());
        updateBatchDigest(batch, parts, operatorId);
        log.info("历史系统批次封存和摘要完成，batchId={}，partCount={}，elapsedMs={}",
                batchId, parts.size(), System.currentTimeMillis() - stageStartedAt);
        log.info("历史系统批次初始化完成，batchId={}，batchCount={}，detailCount={}，elapsedMs={}",
                batchId, plan.batches().size(), allDetails.size(),
                System.currentTimeMillis() - startedAt);
        return plan.batches().size();
    }

    private void insertSystemBatchesInChunks(Long batchId, List<LegacySystemBatchWriteRow> batches, long startedAt,
                                             int batchSize) {
        for (int from = 0; from < batches.size(); from += batchSize) {
            int to = Math.min(from + batchSize, batches.size());
            long chunkStartedAt = System.currentTimeMillis();
            log.info("历史系统批次头写入开始，from={}，to={}，total={}，batchSize={}",
                    from, to, batches.size(), batchSize);
            insertSystemBatchChunkWithRetry(batchId, batches.subList(from, to), from / batchSize + 1);
            log.info("历史系统批次头写入进度，written={}/{}，elapsedMs={}",
                    to, batches.size(), System.currentTimeMillis() - startedAt);
            log.debug("历史系统批次头分块 SQL 完成，from={}，to={}，chunkElapsedMs={}",
                    from, to, System.currentTimeMillis() - chunkStartedAt);
        }
    }

    private void insertBatchDetailsInChunks(Long batchId, List<LegacyBatchDetailWriteRow> details, long startedAt,
                                            int batchSize) {
        for (int from = 0; from < details.size(); from += batchSize) {
            int to = Math.min(from + batchSize, details.size());
            long chunkStartedAt = System.currentTimeMillis();
            log.info("历史系统批次明细写入开始，from={}，to={}，total={}，batchSize={}",
                    from, to, details.size(), batchSize);
            transactionService.insertBatchDetailChunk(batchId, details.subList(from, to));
            log.info("历史系统批次明细写入进度，written={}/{}，elapsedMs={}",
                    to, details.size(), System.currentTimeMillis() - startedAt);
            log.debug("历史系统批次明细分块 SQL 完成，from={}，to={}，chunkElapsedMs={}",
                    from, to, System.currentTimeMillis() - chunkStartedAt);
        }
    }

    private void insertSystemBatchChunkWithRetry(Long batchId, List<LegacySystemBatchWriteRow> rows, int chunkNo) {
        for (int attempt = 1; attempt <= SYSTEM_BATCH_INSERT_RETRIES; attempt++) {
            try {
                transactionService.insertSystemBatchChunk(batchId, rows);
                return;
            } catch (CannotAcquireLockException ex) {
                if (attempt == SYSTEM_BATCH_INSERT_RETRIES) {
                    throw ex;
                }
                log.warn("历史系统批次头分片锁等待失败，将重试，batchId={}，chunkNo={}，attempt={}",
                        batchId, chunkNo, attempt, ex);
                try {
                    Thread.sleep(1000L * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("LEGACY_BATCH_INITIALIZATION_INTERRUPTED", interrupted);
                }
            }
        }
    }

    /**
     * 约束配置值，避免零值导致死循环或过大的单条 SQL 撑爆数据库报文。
     *
     * @return 可用的批量大小
     */
    private int normalizeWriteBatchSize() {
        if (writeBatchSize < 100 || writeBatchSize > 5_000) {
            log.warn("历史系统批次写入大小配置非法，configured={}，fallback={}",
                    writeBatchSize, DEFAULT_WRITE_BATCH_SIZE);
            return DEFAULT_WRITE_BATCH_SIZE;
        }
        return writeBatchSize;
    }

    /**
     * 将快速验证模式收敛到一个或五个历史来源分片的候选规模。
     *
     * @param prepareMode 准备模式
     * @return 全量模式返回 {@code null}，其他模式返回候选上限
     */
    private Integer resolveInitializationLimit(MigrationPrepareMode prepareMode) {
        if (prepareMode == MigrationPrepareMode.SMOKE) {
            // 抽样必须覆盖继承型退料/退货所引用的父 IBD，200 条不足以覆盖同一时间窗口的父链。
            return 1_000;
        }
        if (prepareMode == MigrationPrepareMode.SAMPLE) {
            return 1_000;
        }
        return null;
    }

    private WmsMigrationBatch requireBatch(Long batchId) {
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null || !Integer.valueOf(0).equals(batch.getSourceStatus())) {
            throw new IllegalStateException("LEGACY_BATCH_INITIALIZATION_STATE_INVALID");
        }
        return batch;
    }

    private void validateCandidates(List<LegacyBatchInitializationCandidate> candidates) {
        // 批量校验：一次性收集全部未闭合候选后统一报错，避免逐次试错。
        List<String> invalidIbdIds = new ArrayList<>();
        for (LegacyBatchInitializationCandidate candidate : candidates) {
            if (candidate.getIbdId() == null || candidate.getPdId() == null || candidate.getSkuPdId() == null
                    || candidate.getSystemBatchType() == null || candidate.getSourcePrefix() == null
                    || candidate.getEffectiveAt() == null || candidate.getBusinessDate() == null
                    || (candidate.getBillType() != 0 && candidate.getBillLineId() == 0)) {
                invalidIbdIds.add(String.valueOf(candidate.getIbdId()));
            }
        }
        if (!invalidIbdIds.isEmpty()) {
            throw new IllegalStateException("LEGACY_BATCH_CANDIDATE_NOT_CLOSED:"
                    + String.join(",", invalidIbdIds));
        }
    }

    private LegacyBatchInitializationPlan buildPlan(WmsMigrationBatch batch,
                                                    List<LegacyBatchInitializationCandidate> candidates,
                                                    Long operatorId) {
        Map<String, List<LegacyBatchInitializationCandidate>> groups = new LinkedHashMap<>();
        for (LegacyBatchInitializationCandidate candidate : candidates) {
            String key = candidate.getTenantId() + "|" + candidate.getOrgId() + "|"
                    + candidate.getBillType() + "|" + candidate.getBillId() + "|" + candidate.getSkuPdId();
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(candidate);
        }
        Map<String, Integer> dailySequences = new LinkedHashMap<>();
        List<LegacySystemBatchWriteRow> batches = new ArrayList<>();
        List<LegacyBatchDetailWriteRow> details = new ArrayList<>();
        for (Map.Entry<String, List<LegacyBatchInitializationCandidate>> entry : groups.entrySet()) {
            LegacyBatchInitializationCandidate root = entry.getValue().get(0);
            // 系统批次号在租户、组织内唯一，日流水必须在相同唯一键作用域内独立编号。
            String dailyKey = root.getTenantId() + "|" + root.getOrgId() + "|"
                    + root.getSourcePrefix() + "|" + root.getBusinessDate();
            int sequence = dailySequences.merge(dailyKey, 1, Integer::sum);
            LegacySystemBatchWriteRow systemBatch = buildBatch(batch, root, entry.getKey(), sequence, operatorId);
            batches.add(systemBatch);
            for (LegacyBatchInitializationCandidate candidate : entry.getValue()) {
                details.add(buildDetail(batch, candidate, systemBatch, operatorId));
            }
        }
        return new LegacyBatchInitializationPlan(batches, details);
    }

    private LegacySystemBatchWriteRow buildBatch(WmsMigrationBatch batch, LegacyBatchInitializationCandidate root,
                                                 String sourceIdentity, int sequence, Long operatorId) {
        LegacySystemBatchWriteRow row = new LegacySystemBatchWriteRow();
        // 来源明细需要在批量写入前关联父批次，因此预生成父批次雪花 ID。
        row.setId(IdWorker.getId());
        row.setInitializationNo(batch.getInitializationNo());
        row.setSourceKey(digestService.digestPayload(sourceIdentity));
        // 日流水四位仅为最小宽度，超过 9999 自然扩展为更多位数（与在线 SystemBatchNumberService 语义一致）。
        row.setSystemBatchNo(root.getSourcePrefix() + root.getBusinessDate().format(DATE_FORMAT)
                + String.format(Locale.ROOT, "%04d", sequence));
        row.setSystemBatchType(root.getSystemBatchType());
        row.setSourcePrefix(root.getSourcePrefix());
        row.setPdId(root.getPdId());
        row.setSkuPdId(root.getSkuPdId());
        row.setInboundBillType(root.getBillType());
        row.setInboundBillId(root.getBillId());
        row.setInboundBillLineId(root.getBillLineId());
        row.setInboundBillCode(root.getBillCode());
        row.setInboundBillCreatorId(root.getBillCreatorId());
        row.setInboundBusinessDate(root.getBusinessDate());
        row.setDateSource(root.getDateSource());
        row.setFifoReceivedAt(root.getEffectiveAt());
        row.setOperatorId(operatorId);
        row.setOrgId(root.getOrgId());
        row.setTenantId(root.getTenantId());
        row.setSourceDigest(digestService.digest(row));
        return row;
    }

    private LegacyBatchDetailWriteRow buildDetail(WmsMigrationBatch batch,
                                                  LegacyBatchInitializationCandidate source,
                                                  LegacySystemBatchWriteRow systemBatch, Long operatorId) {
        LegacyBatchDetailWriteRow row = new LegacyBatchDetailWriteRow();
        row.setId(IdWorker.getId());
        row.setInitializationNo(batch.getInitializationNo());
        row.setLegacySystemBatchId(systemBatch.getId());
        row.setOldIbdId(source.getIbdId());
        row.setOldInvId(source.getInvId());
        row.setSourceLineId(source.getBillLineId());
        row.setPdId(source.getPdId());
        row.setSkuPdId(source.getSkuPdId());
        row.setWarehouseType(source.getWarehouseType());
        row.setWarehouseId(source.getWarehouseId());
        row.setPositionId(source.getPositionId());
        row.setSourceQuantity(source.getSourceQuantity());
        row.setRemainingQuantity(source.getRemainingQuantity());
        row.setSourceEffectiveAt(source.getEffectiveAt());
        row.setLegacySaleOrderCode(source.getSaleOrderCode());
        row.setOwnershipType(PUBLIC_STOCK_MARK.equals(source.getSaleOrderCode()) ? 0 : 1);
        row.setTargetBatchTable(source.getTargetBatchTable());
        row.setTargetBatchRecordId(source.getBillLineId());
        row.setTargetPositionTable(source.getTargetPositionTable());
        row.setTargetPositionRecordId(source.getTargetPositionRecordId());
        // 普通明细无拆分子键；列定义为 NOT NULL DEFAULT ''，Java 侧必须同值，
        // 否则全明细排序时 null 键触发比较器 NPE（继承明细为拆分摘要非空）。
        row.setSourceSubKey("");
        row.setOperatorId(operatorId);
        row.setOrgId(source.getOrgId());
        row.setTenantId(source.getTenantId());
        row.setSourceDigest(digestService.digest(row));
        return row;
    }

    private void writeBackBusinessBatches(Long batchId, String initializationNo) {
        writeBackChunks(batchId, initializationNo, "wms_entry_product", transactionService::writeBackPurchaseChunk);
        writeBackChunks(batchId, initializationNo, "pm_production_entry_product",
                transactionService::writeBackProductionChunk);
        writeBackChunks(batchId, initializationNo, "pm_outsourcing_entry_product",
                transactionService::writeBackOutsourcingChunk);
        writeBackChunks(batchId, initializationNo, "wms_other_in_product", transactionService::writeBackOtherChunk);
    }

    private void writeBackChunks(Long batchId, String initializationNo, String targetBatchTable,
                                 java.util.function.BiConsumer<Long, List<LegacyBatchWriteBackRow>> writer) {
        long lastDetailId = 0L;
        while (true) {
            List<Long> detailIds = initializationMapper.selectWriteBackDetailIds(
                    initializationNo, targetBatchTable, lastDetailId, normalizeWriteBatchSize());
            if (detailIds.isEmpty()) {
                return;
            }
            List<LegacyBatchWriteBackRow> rows = initializationMapper.selectWriteBackRows(detailIds);
            if (rows.size() != detailIds.size()) {
                throw new IllegalStateException("LEGACY_BATCH_WRITEBACK_SOURCE_MISSING:" + targetBatchTable);
            }
            validateWriteBackRows(rows, targetBatchTable);
            writer.accept(batchId, rows);
            lastDetailId = detailIds.get(detailIds.size() - 1);
        }
    }

    /**
     * 一个业务产品或仓位行只能回填一个系统批次，避免旧联表 UPDATE 在多行关联时非确定性覆盖。
     */
    private void validateWriteBackRows(List<LegacyBatchWriteBackRow> rows, String targetBatchTable) {
        Map<Long, String> productBatches = new LinkedHashMap<>();
        Map<Long, String> positionBatches = new LinkedHashMap<>();
        for (LegacyBatchWriteBackRow row : rows) {
            validateWriteBackTarget(productBatches, row.getTargetBatchRecordId(), row.getSystemBatchNo(),
                    "PRODUCT", targetBatchTable);
            if (row.getTargetPositionRecordId() != null && row.getTargetPositionRecordId() > 0) {
                String positionValue = row.getSystemBatchNo() + "|" + row.getSystemBatchType();
                validateWriteBackTarget(positionBatches, row.getTargetPositionRecordId(), positionValue,
                        "POSITION", targetBatchTable);
            }
        }
    }

    private void validateWriteBackTarget(Map<Long, String> assignedBatches, Long targetId, String batchValue,
                                         String targetType, String targetBatchTable) {
        String existing = assignedBatches.putIfAbsent(targetId, batchValue);
        if (existing != null && !existing.equals(batchValue)) {
            throw new IllegalStateException("LEGACY_BATCH_WRITEBACK_TARGET_CONFLICT:" + targetBatchTable
                    + ":" + targetType + ":" + targetId);
        }
    }

    /**
     * 产品左连接在同一 IBD 存在多产品时会额外产生未匹配的 0 行；只要该 IBD 已有真实产品行，
     * 这些 0 行不是独立候选，不能参与闭合校验或批次明细写入。
     */
    private List<LegacyBatchInitializationCandidate> normalizeCandidates(
            List<LegacyBatchInitializationCandidate> candidates) {
        // 产品行下存在多条仓位选择行（含 position_id=0 兜底行）时，pos LEFT JOIN 会把同一
        // (ibdId, billLineId) 候选展开成多行；明细唯一键只允许一条，按精确仓位匹配优先去重。
        Map<String, LegacyBatchInitializationCandidate> dedupedByLine = new LinkedHashMap<>();
        for (LegacyBatchInitializationCandidate candidate : candidates) {
            String lineKey = candidate.getIbdId() + "|" + candidate.getBillLineId();
            LegacyBatchInitializationCandidate existing = dedupedByLine.get(lineKey);
            if (existing == null) {
                dedupedByLine.put(lineKey, candidate);
                continue;
            }
            boolean candidateExactPosition = candidate.getTargetPositionRecordId() != null
                    && candidate.getTargetPositionRecordId() != 0;
            boolean existingExactPosition = existing.getTargetPositionRecordId() != null
                    && existing.getTargetPositionRecordId() != 0;
            if (candidateExactPosition && !existingExactPosition) {
                dedupedByLine.put(lineKey, candidate);
            }
        }
        Map<Long, Boolean> hasMatchedLine = new LinkedHashMap<>();
        for (LegacyBatchInitializationCandidate candidate : dedupedByLine.values()) {
            if (candidate.getIbdId() != null && candidate.getBillLineId() != null
                    && candidate.getBillLineId() != 0) {
                hasMatchedLine.put(candidate.getIbdId(), Boolean.TRUE);
            }
        }
        List<LegacyBatchInitializationCandidate> normalized = new ArrayList<>(dedupedByLine.size());
        for (LegacyBatchInitializationCandidate candidate : dedupedByLine.values()) {
            if (candidate.getBillType() != null && candidate.getBillType() != 0
                    && candidate.getBillLineId() != null && candidate.getBillLineId() == 0
                    && Boolean.TRUE.equals(hasMatchedLine.get(candidate.getIbdId()))) {
                continue;
            }
            normalized.add(candidate);
        }
        return normalized;
    }

    private void updateBatchDigest(WmsMigrationBatch batch, List<String> parts, Long operatorId) {
        String digest = digestService.digest(parts);
        if (initializationMapper.updateBatchInitializationDigest(batch.getId(), digest, operatorId) != 1) {
            throw new IllegalStateException("LEGACY_BATCH_DIGEST_UPDATE_CONFLICT");
        }
        // 后续预检查直接复用当前批次对象，必须同步已封存的最终摘要。
        batch.setLegacyBatchInitializationDigest(digest);
    }

}
