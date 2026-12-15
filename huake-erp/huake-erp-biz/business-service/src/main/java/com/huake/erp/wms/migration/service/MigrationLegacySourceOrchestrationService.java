package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.migration.MigrationBalanceSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationBatchInitializationSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillLineInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBindSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationFreezeReleaseSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationInTransitSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationInboundSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationOpenDocumentSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationOutboundSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationOwnershipSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationPickingSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationStocktakeGuardEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.migration.adapter.InTransitSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyBalanceSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyBatchInitializationSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyBindSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyFreezeReleaseSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyInboundSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyOutboundSourceAdapter;
import com.huake.erp.wms.migration.adapter.LegacyPickingSourceAdapter;
import com.huake.erp.wms.migration.adapter.OpenDocumentSourceAdapter;
import com.huake.erp.wms.migration.adapter.OwnershipSourceAdapter;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import com.huake.erp.wms.migration.model.LegacyInboundSourceRecord;
import com.huake.erp.wms.migration.model.MaterialReturnSplitEvidence;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceFragmentBuildCommand;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.model.ReturnInboundSplitClosure;
import com.huake.erp.wms.migration.model.SaleReturnSplitEvidence;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * ERP 旧余额、冻结释放、绑定和出库来源分片编排器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationLegacySourceOrchestrationService {

    private static final int FRAGMENT_LIMIT = 200;

    @Resource
    private LegacyBalanceSourceAdapter balanceAdapter;
    @Resource
    private LegacyFreezeReleaseSourceAdapter freezeReleaseAdapter;
    @Resource
    private LegacyBindSourceAdapter bindAdapter;
    @Resource
    private LegacyOutboundSourceAdapter outboundAdapter;
    @Resource
    private LegacyPickingSourceAdapter pickingAdapter;
    @Resource
    private OpenDocumentSourceAdapter openDocumentAdapter;
    @Resource
    private InTransitSourceAdapter inTransitAdapter;
    @Resource
    private OwnershipSourceAdapter ownershipAdapter;
    @Resource
    private LegacyInboundSourceAdapter inboundAdapter;
    @Resource
    private LegacyBatchInitializationSourceAdapter batchInitializationAdapter;
    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;
    @Resource
    private MigrationDigestService digestService;
    @Resource
    private MigrationSourceFragmentPreparationService preparationService;
    @Resource
    private MigrationTableWatermarkService watermarkService;

    /**
     * 历史来源阶段总数（与 buildLegacyStages 的定义数量一致）。
     */
    private static final int LEGACY_STAGE_TOTAL = 13;

    /**
     * 并行组内同时运行的阶段 runner 上限：限制内存中未消费的分片命令规模（最大段约百 MB 级）。
     */
    private static final int STAGE_RUNNER_PARALLELISM = 2;
    /**
     * 阶段并行分组（0=串行前置；组号越大越靠后，同组内 runner 并行、消费仍按定义顺序）。
     * 依据（交接文档 4.6.2）：依赖链仅「OUTBOUND_LINE_CLOSURE 门禁 → BATCH_INITIALIZATION 地基」，
     * 其余生成段读不同旧库表互不依赖；组内最大内存 = 领先完成未消费的段命令（受 STAGE_RUNNER_PARALLELISM 约束）。
     */
    private static final java.util.Map<String, Integer> STAGE_GROUP = java.util.Map.ofEntries(
            java.util.Map.entry("OUTBOUND_LINE_CLOSURE", 0),
            java.util.Map.entry("BATCH_INITIALIZATION", 0),
            java.util.Map.entry("LEGACY_BALANCE", 1),
            java.util.Map.entry("LEGACY_FREEZE_RELEASE", 1),
            java.util.Map.entry("LEGACY_BIND", 2),
            java.util.Map.entry("LEGACY_OUTBOUND", 2),
            java.util.Map.entry("LEGACY_PICKING", 2),
            java.util.Map.entry("OPEN_DOCUMENT", 2),
            java.util.Map.entry("IN_TRANSIT", 2),
            java.util.Map.entry("OWNERSHIP_CLOSURE", 3),
            java.util.Map.entry("OWNERSHIP", 3),
            java.util.Map.entry("LEGACY_INBOUND", 3),
            java.util.Map.entry("COST_SOURCE", 3));
    /**
     * 阶段 runner 并行线程池：只承载"旧库扫描 + 候选查询"（纯读），分片落库/摘要/游标仍由
     * 编排主线程按阶段定义顺序串行执行，保证 append 事务、批次摘要与续跑游标语义完全不变。
     */
    private final java.util.concurrent.ExecutorService stageRunnerExecutor =
            java.util.concurrent.Executors.newFixedThreadPool(STAGE_RUNNER_PARALLELISM, runnable -> {
                Thread thread = new Thread(runnable, "migration-stage-runner");
                thread.setDaemon(true);
                return thread;
            });

    @javax.annotation.PreDestroy
    public void shutdownStageRunnerExecutor() {
        stageRunnerExecutor.shutdownNow();
    }

    /**
     * 扫描四类旧库存事实并追加来源分片。该方法只写 ERP 迁移表，不调用 WMS。
     *
     * @param batchId    迁移批次
     * @param context    来源扫描上下文
     * @param watermarks 来源水位
     * @return 新增分片
     */
    public List<WmsMigrationSourceFragment> prepare(Long batchId,
                                                    MigrationSourceScanContext context,
                                                    List<MigrationTableWatermarkDto> watermarks) {
        long prepareStartedAt = System.currentTimeMillis();
        log.info("历史来源分片准备开始，batchId={}", batchId);
        WmsMigrationBatch batch = migrationBatchMapper.selectMigrationBatchById(batchId);
        if (batch == null) {
            throw new IllegalStateException("MIGRATION_BATCH_NOT_FOUND");
        }
        int completedSeq = parseCompletedStageSeq(batch);
        if (completedSeq > 0) {
            log.info("历史来源分片续跑，batchId={}，completedStageCode={}，completedStageSeq={}",
                    batchId, batch.getCurrentStageCode(), completedSeq);
        }
        List<MigrationTableWatermarkDto> effectiveWatermarks = watermarks;
        if (effectiveWatermarks == null || effectiveWatermarks.isEmpty()) {
            effectiveWatermarks = watermarkService.capture(batch.getSourceCutoffAt(), batch.getSourceSnapshotRef());
        }
        List<LegacyStage> stages = buildLegacyStages(batchId);
        List<WmsMigrationSourceFragment> appended = new ArrayList<>();
        int seq = 0;
        while (seq < stages.size()) {
            // 按连续相同并行组切分阶段窗口：组内 runner 并行预跑，消费仍按定义顺序串行，
            // 保持 append 事务、批次摘要与 current_stage_code 游标语义与串行版完全一致。
            int group = STAGE_GROUP.getOrDefault(stages.get(seq).stageCode(), 0);
            int windowEnd = seq;
            while (windowEnd < stages.size()
                    && STAGE_GROUP.getOrDefault(stages.get(windowEnd).stageCode(), 0) == group) {
                windowEnd++;
            }
            appended.addAll(runStageWindow(batchId, stages, seq, windowEnd, completedSeq,
                    context, effectiveWatermarks));
            seq = windowEnd;
        }
        log.info("历史来源分片准备完成，batchId={}，fragmentCount={}，elapsedMs={}", batchId, appended.size(),
                System.currentTimeMillis() - prepareStartedAt);
        return appended;
    }

    /**
     * 执行一个并行组窗口：组内 runner 提交线程池并行预跑（受并行度信号量限流），
     * 主线程按阶段定义顺序等待结果并串行消费（校验段推进游标、生成段 append 落库）。
     * 任一 runner 异常时取消同组未启动任务并抛出首个异常，由现有失败落库逻辑接管。
     *
     * @param batchId      迁移批次
     * @param stages       阶段定义全集
     * @param from         窗口起始序号（含）
     * @param to           窗口结束序号（不含）
     * @param completedSeq 续跑已完成阶段数（连续前缀语义）
     * @param context      来源扫描上下文
     * @param watermarks   生效水位
     * @return 本窗口新增分片
     */
    private List<WmsMigrationSourceFragment> runStageWindow(Long batchId, List<LegacyStage> stages,
                                                            int from, int to, int completedSeq,
                                                            MigrationSourceScanContext context,
                                                            List<MigrationTableWatermarkDto> watermarks) {
        // 续跑跳过窗口头部已完成段；若整窗口都已完成则直接返回。
        int runFrom = from;
        while (runFrom < to && runFrom < completedSeq) {
            log.info("历史来源阶段续跑跳过，batchId={}，stage={}，completedStageSeq={}",
                    batchId, stages.get(runFrom).stageCode(), completedSeq);
            runFrom++;
        }
        List<WmsMigrationSourceFragment> appended = new ArrayList<>();
        if (runFrom >= to) {
            return appended;
        }
        java.util.concurrent.Semaphore slots = new java.util.concurrent.Semaphore(STAGE_RUNNER_PARALLELISM);
        java.util.List<java.util.concurrent.Future<List<MigrationSourceFragmentBuildCommand>>> futures =
                new ArrayList<>(to - runFrom);
        for (int i = runFrom; i < to; i++) {
            LegacyStage stage = stages.get(i);
            futures.add(stageRunnerExecutor.submit(() -> {
                slots.acquire();
                try {
                    long startedAt = System.currentTimeMillis();
                    List<MigrationSourceFragmentBuildCommand> commands = new ArrayList<>();
                    stage.runner().accept(context, commands);
                    log.info("历史来源阶段扫描完成，batchId={}，stage={}，elapsedMs={}",
                            batchId, stage.stageCode(), System.currentTimeMillis() - startedAt);
                    return commands;
                } finally {
                    slots.release();
                }
            }));
        }
        for (int i = runFrom; i < to; i++) {
            LegacyStage stage = stages.get(i);
            long stageStartedAt = System.currentTimeMillis();
            List<MigrationSourceFragmentBuildCommand> commands;
            try {
                commands = futures.get(i - runFrom).get();
            } catch (java.util.concurrent.ExecutionException exception) {
                Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                // 取消同组未启动/未完成任务，快速失败由现有失败落库逻辑接管。
                for (java.util.concurrent.Future<?> pending : futures) {
                    pending.cancel(true);
                }
                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException("MIGRATION_STAGE_RUNNER_FAILED:" + stage.stageCode(), cause);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("MIGRATION_STAGE_RUNNER_INTERRUPTED", exception);
            }
            if (stage.validationOnly()) {
                updateCompletedStageSeq(batchId, stage.stageCode());
            } else {
                appended.addAll(preparationService.append(batchId, commands, watermarks,
                        stage.stageCode()));
            }
            log.info("历史来源阶段完成，batchId={}，stage={}，elapsedMs={}", batchId, stage.stageCode(),
                    System.currentTimeMillis() - stageStartedAt);
        }
        return appended;
    }

    /**
     * 解析批次续跑游标：current_stage_code 记录已完成的最末阶段编码，映射为已完成阶段数；
     * 空/不在阶段清单中按 0（从头执行）处理。
     */
    private int parseCompletedStageSeq(WmsMigrationBatch batch) {
        if (batch.getCurrentStageCode() == null || batch.getCurrentStageCode().isBlank()) {
            return 0;
        }
        List<LegacyStage> stages = buildLegacyStages(batch.getId());
        for (int i = 0; i < stages.size(); i++) {
            if (stages.get(i).stageCode().equals(batch.getCurrentStageCode())) {
                return Math.min(i + 1, LEGACY_STAGE_TOTAL);
            }
        }
        return 0;
    }

    /**
     * 校验类阶段（无分片产出）完成后单独推进续跑游标。
     */
    private void updateCompletedStageSeq(Long batchId, String stageCode) {
        migrationBatchMapper.update(null, Wrappers.<WmsMigrationBatch>lambdaUpdate()
                .eq(WmsMigrationBatch::getId, batchId)
                .set(WmsMigrationBatch::getCurrentStageCode, stageCode));
    }

    /**
     * 历史来源阶段的有序定义：生成类阶段产出分片命令，校验类阶段只做门禁。
     */
    private List<LegacyStage> buildLegacyStages(Long batchId) {
        List<LegacyStage> stages = new ArrayList<>();
        stages.add(new LegacyStage("OUTBOUND_LINE_CLOSURE", true, (context, commands) ->
                validateOutboundLineClosure(context)));
        stages.add(new LegacyStage("BATCH_INITIALIZATION", false, (context, commands) ->
                appendBatchInitializationStage(commands, context, batchId)));
        stages.add(new LegacyStage("LEGACY_BALANCE", false, (context, commands) ->
                appendStage(commands, "LEGACY_BALANCE", context, balanceAdapter::scan)));
        stages.add(new LegacyStage("LEGACY_FREEZE_RELEASE", false, (context, commands) ->
                appendStage(commands, "LEGACY_FREEZE_RELEASE", context, freezeReleaseAdapter::scan)));
        stages.add(new LegacyStage("LEGACY_BIND", false, (context, commands) ->
                appendStage(commands, "LEGACY_BIND", context, bindAdapter::scan)));
        stages.add(new LegacyStage("LEGACY_OUTBOUND", false, (context, commands) ->
                appendStage(commands, "LEGACY_OUTBOUND", context, outboundAdapter::scan)));
        stages.add(new LegacyStage("LEGACY_PICKING", false, (context, commands) ->
                appendStage(commands, "LEGACY_PICKING", context, pickingAdapter::scan)));
        stages.add(new LegacyStage("OPEN_DOCUMENT", false, (context, commands) ->
                appendOpenDocumentStage(commands, context)));
        stages.add(new LegacyStage("IN_TRANSIT", false, (context, commands) ->
                appendInTransitStage(commands, context)));
        stages.add(new LegacyStage("OWNERSHIP_CLOSURE", true, (context, commands) ->
                validatePreparedOwnership(context)));
        stages.add(new LegacyStage("OWNERSHIP", false, (context, commands) ->
                appendStage(commands, "OWNERSHIP", context, ownershipAdapter::scan)));
        stages.add(new LegacyStage("LEGACY_INBOUND", false, (context, commands) ->
                appendInboundStage(commands, context)));
        stages.add(new LegacyStage("COST_SOURCE", false, (context, commands) ->
                appendEmptyStage(commands, "COST_SOURCE")));
        return stages;
    }

    /**
     * 历史来源阶段定义。
     *
     * @param stageCode      阶段编码
     * @param validationOnly 是否为无分片产出的校验类阶段
     * @param runner         阶段执行器（生成类填充分片命令，校验类忽略命令入参）
     */
    private record LegacyStage(String stageCode, boolean validationOnly,
                               BiConsumer<MigrationSourceScanContext,
                                       List<MigrationSourceFragmentBuildCommand>> runner) {
    }

    /**
     * 为暂无来源记录的阶段创建唯一、可重放的空占位分片。
     *
     * @param commands 来源分片命令
     * @param stage    阶段编码
     */
    private void appendEmptyStage(List<MigrationSourceFragmentBuildCommand> commands, String stage) {
        commands.add(new MigrationSourceFragmentBuildCommand(stage, 1L, true,
                "0", "0", List.of(), 0));
    }

    /**
     * 在 ERP 批次初始化和正式来源分片生成前校验出库业务产品行闭合情况。
     *
     * @param context 来源扫描上下文
     */
    public void validateOutboundLineClosure(MigrationSourceScanContext context) {
        MigrationSourceDryRunResult dryRun = outboundAdapter.dryRun(context);
        boolean blocked = dryRun.getIssues().stream()
                .anyMatch(issue -> Integer.valueOf(2).equals(issue.getSeverity())
                        && issue.getAffectedCount() != null && issue.getAffectedCount() > 0);
        if (blocked) {
            throw new IllegalStateException("PRECHECK_BLOCKED_OUTBOUND_BUSINESS_LINE");
        }
    }

    /**
     * 在封存货权来源前执行准备后闭合校验。
     *
     * @param context 来源扫描上下文
     */
    private void validatePreparedOwnership(MigrationSourceScanContext context) {
        // SMOKE/SAMPLE 只准备有限分片，未覆盖全量 IBD，不能执行依赖完整批次明细的闭合门禁。
        if (context.maxFragmentsPerStage() > 0) {
            log.info("跳过有限准备模式的货权闭合校验，maxFragmentsPerStage={}",
                    context.maxFragmentsPerStage());
            return;
        }
        MigrationSourceDryRunResult dryRun = ownershipAdapter.dryRunPrepared(context);
        if (!dryRun.getIssues().isEmpty()) {
            throw new IllegalStateException("PRECHECK_BLOCKED_OWNERSHIP_SOURCE");
        }
    }

    /**
     * 先封存 ERP 历史批次来源，供 WMS 生成目标 system_batch 后建立对象映射。
     */
    private void appendBatchInitializationStage(List<MigrationSourceFragmentBuildCommand> commands,
                                                MigrationSourceScanContext context, Long batchId) {
        WmsMigrationBatch batch = migrationBatchMapper.selectMigrationBatchById(batchId);
        if (batch == null || batch.getInitializationNo() == null || batch.getInitializationNo().isBlank()) {
            throw new IllegalStateException("BATCH_INITIALIZATION_NO_MISSING");
        }
        MigrationSourceDryRunResult dryRun = batchInitializationAdapter.dryRun(context,
                batch.getInitializationNo());
        if (!dryRun.getIssues().isEmpty()) {
            throw new IllegalStateException("PRECHECK_BLOCKED_BATCH_INITIALIZATION_SOURCE");
        }
        appendStage(commands, "BATCH_INITIALIZATION", context,
                (lastId, limit) -> batchInitializationAdapter.scan(context, batch.getInitializationNo(), lastId,
                        limit));
    }

    private void appendInboundStage(List<MigrationSourceFragmentBuildCommand> commands,
                                    MigrationSourceScanContext context) {
        long fragmentNo = 1L;
        Long lastId = 0L;
        List<LegacyInboundSourceRecord> saleReturnRoots = new ArrayList<>();
        List<LegacyInboundSourceRecord> materialReturnRoots = new ArrayList<>();
        while (true) {
            if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                if (!saleReturnRoots.isEmpty() || !materialReturnRoots.isEmpty()) {
                    appendReturnTimelineFragment(commands, context, fragmentNo, lastId,
                            saleReturnRoots, materialReturnRoots);
                } else {
                    replaceFinalCommand(commands, "LEGACY_INBOUND");
                }
                return;
            }
            List<LegacyInboundSourceRecord> records = inboundAdapter.scan(context, lastId, FRAGMENT_LIMIT);
            if (records.isEmpty()) {
                if (saleReturnRoots.isEmpty() && materialReturnRoots.isEmpty()) {
                    commands.add(new MigrationSourceFragmentBuildCommand("LEGACY_INBOUND", fragmentNo, true,
                            String.valueOf(lastId), String.valueOf(lastId), List.of(), 0));
                } else {
                    appendReturnTimelineFragment(commands, context, fragmentNo, lastId,
                            saleReturnRoots, materialReturnRoots);
                }
                return;
            }
            List<LegacyInboundSourceRecord> ordinary = records.stream()
                    .filter(record -> !isReturnType(record.getBillType())).toList();
            List<LegacyInboundSourceRecord> saleReturns = records.stream()
                    .filter(record -> BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue()
                            .equals(record.getBillType())).toList();
            saleReturnRoots.addAll(saleReturns);
            materialReturnRoots.addAll(records.stream()
                    .filter(record -> BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue()
                            .equals(record.getBillType()))
                    .toList());
            List<MigrationInboundSourceDto> sources = new ArrayList<>(inboundAdapter.toInboundSourceDtos(ordinary));
            long cursor = records.get(records.size() - 1).getIbdId();
            boolean finalFragment = records.size() < FRAGMENT_LIMIT
                    && saleReturnRoots.isEmpty() && materialReturnRoots.isEmpty();
            commands.add(new MigrationSourceFragmentBuildCommand("LEGACY_INBOUND", fragmentNo,
                    finalFragment, String.valueOf(lastId), String.valueOf(cursor), sources, 0));
            lastId = cursor;
            if (records.size() < FRAGMENT_LIMIT) {
                if (!saleReturnRoots.isEmpty() || !materialReturnRoots.isEmpty()) {
                    appendReturnTimelineFragment(commands, context, fragmentNo + 1, lastId,
                            saleReturnRoots, materialReturnRoots);
                }
                return;
            }
            fragmentNo++;
        }
    }

    /**
     * 分来源类型封存在途事实，避免一个 SQL 同时物化采购、生产、委外和调拨产品派生表。
     *
     * @param commands 来源分片构造命令
     * @param context  来源扫描上下文
     */
    private void appendInTransitStage(List<MigrationSourceFragmentBuildCommand> commands,
                                      MigrationSourceScanContext context) {
        List<MigrationSourceFragmentBuildCommand> stageCommands = new ArrayList<>();
        long fragmentNo = 1L;
        for (Integer sourceType : inTransitAdapter.supportedSourceTypes()) {
            Long lastId = 0L;
            while (true) {
                if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                    break;
                }
                List<MigrationInTransitSourceDto> records = inTransitAdapter.scan(context, sourceType, lastId,
                        FRAGMENT_LIMIT);
                if (records.isEmpty()) {
                    break;
                }
                long cursor = extractId(records.get(records.size() - 1));
                if (cursor <= lastId) {
                    throw new IllegalStateException("IN_TRANSIT_SOURCE_CURSOR_NOT_ADVANCED:" + sourceType);
                }
                stageCommands.add(new MigrationSourceFragmentBuildCommand("IN_TRANSIT", fragmentNo, false,
                        inTransitCursor(sourceType, lastId), inTransitCursor(sourceType, cursor), records, 0));
                fragmentNo++;
                lastId = cursor;
                if (records.size() < FRAGMENT_LIMIT) {
                    break;
                }
            }
        }
        if (stageCommands.isEmpty()) {
            commands.add(new MigrationSourceFragmentBuildCommand("IN_TRANSIT", 1L, true,
                    inTransitCursor(0, 0L), inTransitCursor(0, 0L), List.of(), 0));
            return;
        }
        MigrationSourceFragmentBuildCommand lastCommand = stageCommands.remove(stageCommands.size() - 1);
        stageCommands.add(new MigrationSourceFragmentBuildCommand(lastCommand.stageCode(), lastCommand.fragmentNo(),
                true, lastCommand.sourceCursorStart(), lastCommand.sourceCursorEnd(), lastCommand.records(),
                lastCommand.childRecordCount()));
        commands.addAll(stageCommands);
    }

    /**
     * 以来源类型和 IBD 主键共同记录在途分页游标，避免跨类型游标重复。
     */
    private String inTransitCursor(Integer sourceType, Long ibdId) {
        return sourceType + ":" + ibdId;
    }

    /**
     * 在完整读取 IBD 后统一重建退货时间轴，避免分页重复消费同一旧 OBD。
     *
     * @param commands            来源分片命令
     * @param context             来源扫描上下文
     * @param fragmentNo          分片序号
     * @param lastId              入库根游标
     * @param saleReturnRoots     销售退货入库根
     * @param materialReturnRoots 生产或委外退料入库根
     */
    private void appendReturnTimelineFragment(List<MigrationSourceFragmentBuildCommand> commands,
                                              MigrationSourceScanContext context,
                                              long fragmentNo,
                                              Long lastId,
                                              List<LegacyInboundSourceRecord> saleReturnRoots,
                                              List<LegacyInboundSourceRecord> materialReturnRoots) {
        if (saleReturnRoots.isEmpty() && materialReturnRoots.isEmpty()) {
            return;
        }
        List<MigrationInboundSourceDto> sources = new ArrayList<>();
        if (!saleReturnRoots.isEmpty()) {
            List<Long> billIds = saleReturnRoots.stream().map(LegacyInboundSourceRecord::getBillId)
                    .distinct().toList();
            List<SaleReturnSplitEvidence> evidences = inboundAdapter.scanSaleReturnEvidence(context, billIds);
            List<ReturnInboundSplitClosure> closures = inboundAdapter.closeSaleReturnSplits(saleReturnRoots, evidences);
            sources.addAll(inboundAdapter.toSaleReturnSourceDtos(saleReturnRoots, closures));
        }
        if (!materialReturnRoots.isEmpty()) {
            List<Long> billIds = materialReturnRoots.stream().map(LegacyInboundSourceRecord::getBillId)
                    .distinct().toList();
            List<MaterialReturnSplitEvidence> evidences = inboundAdapter.scanMaterialReturnEvidence(context, billIds);
            List<ReturnInboundSplitClosure> closures = inboundAdapter.closeMaterialReturnSplits(materialReturnRoots,
                    evidences);
            sources.addAll(inboundAdapter.toMaterialReturnSourceDtos(materialReturnRoots, closures));
        }
        commands.add(new MigrationSourceFragmentBuildCommand("LEGACY_INBOUND", fragmentNo, true,
                String.valueOf(lastId), String.valueOf(lastId), sources, 0));
    }

    private boolean isReturnType(Integer billType) {
        return BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue().equals(billType)
                || BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue().equals(billType);
    }

    /**
     * 追加未完结单据来源，并将当前仍有效的仓库盘点锁作为保护证据随同封存。
     *
     * <p>盘点锁不是业务单据，不能伪装成库存余额；使用 OPEN_DOCUMENT 阶段的
     * 类型化载荷承载保护证据，WMS 侧只消费其 stocktakeGuardEvidence 字段。</p>
     *
     * @param commands 来源分片命令
     * @param context  来源扫描上下文
     */
    private void appendOpenDocumentStage(List<MigrationSourceFragmentBuildCommand> commands,
                                         MigrationSourceScanContext context) {
        List<MigrationSourceFragmentBuildCommand> stageCommands = new ArrayList<>();
        appendStage(stageCommands, "OPEN_DOCUMENT", context, openDocumentAdapter::scan);
        List<MigrationOpenDocumentSourceDto> guardSources = balanceAdapter.scanStocktakeGuards(context).stream()
                .map(this::toStocktakeGuardSource)
                .toList();
        if (!guardSources.isEmpty()) {
            MigrationSourceFragmentBuildCommand finalCommand = stageCommands.remove(stageCommands.size() - 1);
            List<Object> records = new ArrayList<>(finalCommand.records());
            records.addAll(guardSources);
            stageCommands.add(new MigrationSourceFragmentBuildCommand(
                    finalCommand.stageCode(), finalCommand.fragmentNo(), true,
                    finalCommand.sourceCursorStart(), finalCommand.sourceCursorEnd(), records,
                    finalCommand.childRecordCount()));
        }
        commands.addAll(stageCommands);
    }

    /**
     * 将旧盘点锁转换为带保护证据的类型化来源记录。
     */
    private MigrationOpenDocumentSourceDto toStocktakeGuardSource(
            MigrationStocktakeGuardEvidenceDto evidence) {
        if (evidence.getLockId() == null || evidence.getStartedAt() == null
                || evidence.getWarehouseId() == null || evidence.getCheckId() == null) {
            throw new IllegalStateException("STOCKTAKE_GUARD_SOURCE_NOT_CLOSED");
        }
        MigrationOpenDocumentSourceDto source = new MigrationOpenDocumentSourceDto();
        source.setTenantId(evidence.getTenantId());
        source.setOrgId(evidence.getOrgId());
        source.setSourceTable("wms_inventory_lock");
        source.setSourcePrimaryKey(String.valueOf(evidence.getLockId()));
        source.setSourceSubKey(evidence.getActiveGuardKey());
        source.setSourceEffectiveAt(evidence.getStartedAt());
        MigrationBillInfoDto bill = new MigrationBillInfoDto();
        bill.setOrderType(BizSourceBillTypeEnum.INVENTORY_CHECK_SHEET.getValue());
        bill.setOrderId(evidence.getCheckId());
        bill.setOrderCode(evidence.getCheckCode());
        bill.setCreatorId(evidence.getCheckCreatorId());
        bill.setStatus(1);
        source.setBill(bill);
        MigrationBillLineInfoDto guardLine = new MigrationBillLineInfoDto();
        guardLine.setLineId(evidence.getLockId());
        guardLine.setLineKey(evidence.getActiveGuardKey());
        guardLine.setWarehouseId(evidence.getWarehouseId());
        guardLine.setQuantity(java.math.BigDecimal.ZERO);
        source.setLines(List.of(guardLine));
        source.setStableKey(evidence.getActiveGuardKey());
        source.setFollowUpRule("STOCKTAKE_GUARD_FROM_LEGACY_LOCK");
        source.setStocktakeGuardEvidence(evidence);
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    private <T> void appendStage(List<MigrationSourceFragmentBuildCommand> commands, String stage,
                                 MigrationSourceScanContext context, SourceScanner<T> scanner) {
        long fragmentNo = 1L;
        Long lastId = 0L;
        while (true) {
            if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                replaceFinalCommand(commands, stage);
                return;
            }
            List<T> records = scanner.scan(context, lastId, FRAGMENT_LIMIT);
            if (records.isEmpty()) {
                commands.add(new MigrationSourceFragmentBuildCommand(stage, fragmentNo, true,
                        String.valueOf(lastId), String.valueOf(lastId), List.of(), 0));
                return;
            }
            long cursor = extractId(records.get(records.size() - 1));
            if (cursor <= lastId) {
                throw new IllegalStateException("LEGACY_SOURCE_CURSOR_NOT_ADVANCED:" + stage);
            }
            commands.add(new MigrationSourceFragmentBuildCommand(stage, fragmentNo,
                    records.size() < FRAGMENT_LIMIT, String.valueOf(lastId), String.valueOf(cursor), records, 0));
            lastId = cursor;
            if (records.size() < FRAGMENT_LIMIT) {
                return;
            }
            fragmentNo++;
        }
    }

    private <T> void appendStage(List<MigrationSourceFragmentBuildCommand> commands, String stage,
                                 MigrationSourceScanContext context, BatchSourceScanner<T> scanner) {
        long fragmentNo = 1L;
        Long lastId = 0L;
        while (true) {
            if (context.maxFragmentsPerStage() > 0 && fragmentNo > context.maxFragmentsPerStage()) {
                replaceFinalCommand(commands, stage);
                return;
            }
            List<T> records = scanner.scan(lastId, FRAGMENT_LIMIT);
            if (records.isEmpty()) {
                commands.add(new MigrationSourceFragmentBuildCommand(stage, fragmentNo, true,
                        String.valueOf(lastId), String.valueOf(lastId), List.of(), 0));
                return;
            }
            long cursor = extractId(records.get(records.size() - 1));
            commands.add(new MigrationSourceFragmentBuildCommand(stage, fragmentNo,
                    records.size() < FRAGMENT_LIMIT, String.valueOf(lastId), String.valueOf(cursor), records, 0));
            lastId = cursor;
            if (records.size() < FRAGMENT_LIMIT) {
                return;
            }
            fragmentNo++;
        }
    }

    /**
     * 抽样扫描提前结束时，将该阶段最后一个分片标记为尾片。
     *
     * @param commands 已生成的来源分片
     * @param stage    阶段编码
     */
    private void replaceFinalCommand(List<MigrationSourceFragmentBuildCommand> commands, String stage) {
        for (int index = commands.size() - 1; index >= 0; index--) {
            MigrationSourceFragmentBuildCommand command = commands.get(index);
            if (stage.equals(command.stageCode())) {
                if (!command.finalFragmentFlag()) {
                    commands.set(index, new MigrationSourceFragmentBuildCommand(
                            command.stageCode(), command.fragmentNo(), true, command.sourceCursorStart(),
                            command.sourceCursorEnd(), command.records(), command.childRecordCount()));
                }
                return;
            }
        }
        commands.add(new MigrationSourceFragmentBuildCommand(stage, 1L, true, "0", "0", List.of(), 0));
    }

    private long extractId(Object value) {
        if (value instanceof MigrationBatchInitializationSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationBalanceSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationFreezeReleaseSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationBindSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationOutboundSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationPickingSourceDto item) {
            // 拣货阶段三路来源（OBD 证据/已拣未发/委外已拣未发）SQL 游标列不同，适配器按段位偏移
            // 生成 scanCursor；无 scanCursor 的历史路径回退 sourcePrimaryKey 保持兼容。
            if (item.getScanCursor() != null) {
                return item.getScanCursor();
            }
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationOpenDocumentSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationInTransitSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        if (value instanceof MigrationOwnershipSourceDto item) {
            return parseCursor(item.getSourcePrimaryKey());
        }
        throw new IllegalArgumentException("LEGACY_SOURCE_CURSOR_UNSUPPORTED");
    }

    /**
     * 逆向来源键带有动作后缀，游标仍按对应物理来源主键推进。
     */
    private long parseCursor(String sourcePrimaryKey) {
        if (sourcePrimaryKey == null || sourcePrimaryKey.isBlank()) {
            throw new IllegalArgumentException("LEGACY_SOURCE_CURSOR_MISSING");
        }
        int separator = sourcePrimaryKey.indexOf(':');
        String physicalKey = separator > 0 ? sourcePrimaryKey.substring(0, separator) : sourcePrimaryKey;
        try {
            return Long.parseLong(physicalKey);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("LEGACY_SOURCE_CURSOR_INVALID:" + sourcePrimaryKey, exception);
        }
    }

    @FunctionalInterface
    private interface SourceScanner<T> {
        List<T> scan(MigrationSourceScanContext context, Long lastId, Integer limit);
    }

    @FunctionalInterface
    private interface BatchSourceScanner<T> {
        List<T> scan(Long lastId, Integer limit);
    }
}
