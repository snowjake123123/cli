package com.huake.erp.wms.migration.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.migration.adapter.LegacyBillAdapterRegistry;
import com.huake.erp.wms.migration.adapter.MigrationSourceStageAdapter;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationDryRunRequest;
import com.huake.erp.wms.migration.model.MigrationDryRunResponse;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.model.MigrationSourceScope;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ERP 历史迁移只读预演服务。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Service
@Slf4j
public class MigrationDryRunService {

    private static final int SEVERITY_INFO = 0;
    private static final int SEVERITY_WARNING = 1;
    private static final int SEVERITY_BLOCKING = 2;

    @Resource
    private MigrationDryRunMapper migrationDryRunMapper;
    @Resource
    private LegacyBillAdapterRegistry legacyBillAdapterRegistry;

    @Resource
    private List<MigrationSourceStageAdapter> sourceStageAdapters;


    /**
     * 在来源适配器完成前返回明确阻断，禁止把未扫描结果伪装成通过。
     *
     * @param request 预演请求
     * @return 预演结果
     */
    @Transactional(readOnly = true)
    public MigrationDryRunResponse dryRun(MigrationDryRunRequest request) {
        validateRequest(request);
        long startTime = System.currentTimeMillis();
        log.info("ERP历史迁移dry-run开始，cutoffAt={}，sourceSchemaVersion={}",
                request.getSourceCutoffAt(), request.getSourceSchemaVersion());
        // 全局迁移由请求范围决定；token 仅用于认证和权限，不作为数据过滤条件。
        List<MigrationDryRunIssue> issues = new ArrayList<>();
        Map<String, Long> candidates = new LinkedHashMap<>();

        MigrationSourceScanContext scanContext = new MigrationSourceScanContext(request.getSourceCutoffAt());
        log.info("ERP历史迁移dry-run阶段开始，stage=MASTER_DATA");
        invokeMasterDataAdapters(scanContext, issues, candidates);
        log.info("ERP历史迁移dry-run阶段完成，stage=MASTER_DATA");
        log.info("ERP历史迁移dry-run阶段开始，stage=DOCUMENT");
        MigrationSourceDryRunResult documentResult = invokeDocumentAdapters(scanContext, issues, candidates);
        log.info("ERP历史迁移dry-run阶段完成，stage=DOCUMENT");
        log.info("ERP历史迁移dry-run阶段开始，stage=LEGACY_FACT");
        MigrationSourceDryRunResult factResult = invokeLegacyFactAdapters(scanContext, issues, candidates);
        log.info("ERP历史迁移dry-run阶段完成，stage=LEGACY_FACT");
        log.info("ERP历史迁移dry-run阶段开始，stage=ACTION_SCOPE");
        inspectLegacyActionAdapterGap(scanContext, issues, candidates);
        log.info("ERP历史迁移dry-run阶段完成，stage=ACTION_SCOPE");
        log.info("ERP历史迁移dry-run阶段开始，stage=LEGACY_INBOUND");
        MigrationSourceDryRunResult sourceResult = dryRunLegacyInbound(scanContext);
        log.info("ERP历史迁移dry-run阶段完成，stage=LEGACY_INBOUND");
        issues.addAll(sourceResult.getIssues());
        candidates.putAll(sourceResult.getCandidateCounts());
        log.info("ERP历史迁移dry-run阶段开始，stage=LEGACY_GUARD");
        addBlockingCount(issues, "DUPLICATE_UNREVERSED_OBD", "LEGACY_OUTBOUND", SEVERITY_BLOCKING,
                migrationDryRunMapper.countDuplicateOutbound(request.getSourceCutoffAt()),
                "先执行受保护的重复 OBD 修复脚本，再重跑阶段 0 门禁");
        addBlockingCount(issues, "OUTBOUND_BINDING_NOT_UNIQUE", "LEGACY_BIND", SEVERITY_BLOCKING,
                migrationDryRunMapper.countOutboundBindingMismatch(request.getSourceCutoffAt()),
                "修复出库时间对应的冻结绑定区间，不能按时间或仓位猜测");

        long operationGuardCandidates = migrationDryRunMapper.countOperationGuardCandidates();
        candidates.put("OPERATION_GUARD_CANDIDATES", operationGuardCandidates);
        addGuardCandidateIssue(issues, operationGuardCandidates, "OPERATION_GUARD_SOURCE_CANDIDATE",
                "SKIPPED_NO_ACTIVE_OPERATION_GUARD", "OPERATION_GUARD",
                "有当前锁定时按 inv_id -> 锁定 IBD -> 入库单唯一解析并建立保护");
        addBlockingCount(issues, "OPERATION_GUARD_SOURCE_NOT_UNIQUE", "OPERATION_GUARD", SEVERITY_BLOCKING,
                migrationDryRunMapper.countOperationGuardSourceMismatch(),
                "补齐锁定数量对应的唯一入库实收来源，数量或单据不唯一时不得迁移");

        long stocktakeGuardCandidates = migrationDryRunMapper.countStocktakeGuardCandidates();
        candidates.put("STOCKTAKE_GUARD_WAREHOUSES", stocktakeGuardCandidates);
        addGuardCandidateIssue(issues, stocktakeGuardCandidates, "STOCKTAKE_GUARD_SOURCE_CANDIDATE",
                "SKIPPED_NO_ACTIVE_STOCKTAKE_GUARD", "STOCKTAKE_GUARD",
                "有活动盘点锁时按旧锁定时间建立仓库级盘点保护");
        long stocktakeGuardMismatchCount = migrationDryRunMapper.countStocktakeGuardSourceMismatch();
        List<Long> stocktakeGuardMismatchIds = migrationDryRunMapper.selectStocktakeGuardMismatchIds();
        addBlockingCount(issues, "STOCKTAKE_GUARD_SOURCE_NOT_UNIQUE", "STOCKTAKE_GUARD", SEVERITY_BLOCKING,
                stocktakeGuardMismatchCount,
                "按盘点单check_state判断保护是否仍有效；未完成/执行中仍需保留保护，"
                        + "终态锁、孤儿锁、仓库/组织不一致或缺少锁定时间的来源需处理");
        addBlockingCount(issues, "STOCKTAKE_GUARD_MULTIPLE_ACTIVE", "STOCKTAKE_GUARD", SEVERITY_BLOCKING,
                migrationDryRunMapper.countMultipleActiveStocktakeWarehouses(),
                "同一仓库只能保留一个活动盘点单，先处理并发盘点锁");
        log.info("ERP历史迁移dry-run阶段完成，stage=LEGACY_GUARD");

        MigrationDryRunResponse response = new MigrationDryRunResponse();
        response.setSourceCutoffAt(request.getSourceCutoffAt());
        response.setIssues(issues);
        response.setCandidateCounts(candidates);
        Map<String, List<String>> blockingRecordIds = new LinkedHashMap<>();
        if (!stocktakeGuardMismatchIds.isEmpty()) {
            blockingRecordIds.put("STOCKTAKE_GUARD_SOURCE_NOT_UNIQUE",
                    stocktakeGuardMismatchIds.stream().map(String::valueOf).toList());
        }
        sourceResult.getIssueRecordIds().forEach((code, ids) -> blockingRecordIds.put(code, new ArrayList<>(ids)));
        factResult.getIssueRecordIds().forEach((code, ids) -> blockingRecordIds.putIfAbsent(code, new ArrayList<>(ids)));
        documentResult.getIssueRecordIds().forEach((code, ids) -> blockingRecordIds.putIfAbsent(code, new ArrayList<>(ids)));
        response.setBlockingRecordIds(blockingRecordIds);
        response.setBlockingIssueCodes(issues.stream()
                .filter(issue -> issue.getSeverity() == SEVERITY_BLOCKING && issue.getAffectedCount() > 0)
                .map(MigrationDryRunIssue::getIssueCode)
                .distinct()
                .toList());
        response.setBlockingIssueCount(response.getBlockingIssueCodes().size());
        response.setBlockingRecordCount(issues.stream()
                .filter(issue -> issue.getSeverity() == SEVERITY_BLOCKING)
                .mapToLong(MigrationDryRunIssue::getAffectedCount)
                .sum());
        response.setPassed(response.getBlockingIssueCount() == 0);
        log.info("ERP历史迁移dry-run完成，blockingIssueCount={}，candidateCounts={}，耗时={}ms",
                response.getBlockingIssueCount(), candidates, System.currentTimeMillis() - startTime);
        return response;
    }

    /**
     * 主数据阶段不依赖关系单据类型注册表，必须显式执行 SKU、仓库和仓位的闭合检查。
     *
     * @param context    来源扫描上下文
     * @param issues     问题集合
     * @param candidates 候选数量
     */
    private void invokeMasterDataAdapters(MigrationSourceScanContext context,
                                          List<MigrationDryRunIssue> issues,
                                          Map<String, Long> candidates) {
        sourceStageAdapters.stream()
                .filter(adapter -> adapter.sourceKind() == MigrationSourceKind.MASTER_SKU
                        || adapter.sourceKind() == MigrationSourceKind.MASTER_WAREHOUSE
                        || adapter.sourceKind() == MigrationSourceKind.MASTER_POSITION)
                .forEach(adapter -> {
                    long startTime = System.currentTimeMillis();
                    log.info("ERP历史迁移dry-run适配器开始，sourceKind={}", adapter.sourceKind());
                    MigrationSourceDryRunResult result = adapter.dryRun(context);
                    issues.addAll(result.getIssues());
                    candidates.putAll(result.getCandidateCounts());
                    log.info("ERP历史迁移dry-run适配器完成，sourceKind={}，耗时={}ms",
                            adapter.sourceKind(), System.currentTimeMillis() - startTime);
                });
    }

    /**
     * 执行未完结单据、在途和货权来源的结构化预演。
     */
    private MigrationSourceDryRunResult invokeDocumentAdapters(MigrationSourceScanContext context,
                                                               List<MigrationDryRunIssue> issues,
                                                               Map<String, Long> candidates) {
        MigrationSourceDryRunResult combined = new MigrationSourceDryRunResult();
        sourceStageAdapters.stream()
                .filter(adapter -> adapter.sourceKind() == MigrationSourceKind.OPEN_DOCUMENT
                        || adapter.sourceKind() == MigrationSourceKind.IN_TRANSIT
                        || adapter.sourceKind() == MigrationSourceKind.OWNERSHIP)
                .forEach(adapter -> {
                    long startTime = System.currentTimeMillis();
                    log.info("ERP历史迁移dry-run适配器开始，sourceKind={}", adapter.sourceKind());
                    MigrationSourceDryRunResult result = adapter.dryRun(context);
                    issues.addAll(result.getIssues());
                    candidates.putAll(result.getCandidateCounts());
                    combined.merge(result);
                    log.info("ERP历史迁移dry-run适配器完成，sourceKind={}，耗时={}ms",
                            adapter.sourceKind(), System.currentTimeMillis() - startTime);
                });
        return combined;
    }

    private MigrationSourceDryRunResult dryRunLegacyInbound(MigrationSourceScanContext context) {
        long startTime = System.currentTimeMillis();
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        log.info("ERP历史迁移入库来源范围查询开始");
        List<MigrationSourceScope> scopes = migrationDryRunMapper.selectLegacyInboundScopes(
                context.sourceCutoffAt());
        log.info("ERP历史迁移入库来源范围查询完成，scopeCount={}，耗时={}ms",
                scopes.size(), System.currentTimeMillis() - startTime);
        List<MigrationSourceScope> unsupportedScopes = legacyBillAdapterRegistry.unsupportedScopes(scopes);
        long unsupportedRecords = unsupportedScopes.stream()
                .map(MigrationSourceScope::getRecordCount)
                .filter(count -> count != null && count > 0)
                .mapToLong(Long::longValue)
                .sum();
        result.getCandidateCounts().put("LEGACY_INBOUND_SOURCE_SCOPES", (long) scopes.size());
        result.getCandidateCounts().put("UNSUPPORTED_INBOUND_SOURCE_ROOTS", unsupportedRecords);
        addBlockingCount(result.getIssues(), "SOURCE_BILL_TYPE_UNSUPPORTED", "ADAPTER_REGISTRY",
                SEVERITY_BLOCKING, unsupportedRecords, "补充固定sourceKind+billType适配器后重新预演");
        Set<MigrationSourceStageAdapter> invokedAdapters = new HashSet<>();
        for (MigrationSourceScope scope : scopes) {
            if (unsupportedScopes.contains(scope)) {
                continue;
            }
            MigrationSourceStageAdapter adapter = legacyBillAdapterRegistry.requireAdapter(
                    MigrationSourceKind.LEGACY_INBOUND, scope.getBillType());
            if (invokedAdapters.add(adapter)) {
                long adapterStartTime = System.currentTimeMillis();
                log.info("ERP历史迁移入库适配器开始，sourceKind={}，billType={}",
                        adapter.sourceKind(), scope.getBillType());
                result.merge(adapter.dryRun(context));
                log.info("ERP历史迁移入库适配器完成，sourceKind={}，billType={}，耗时={}ms",
                        adapter.sourceKind(), scope.getBillType(), System.currentTimeMillis() - adapterStartTime);
            }
        }
        log.info("ERP历史迁移入库来源预演完成，scopeCount={}，耗时={}ms",
                scopes.size(), System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * 将生产旧动作表中真实出现的单据类型与固定适配器清单做差集。
     *
     * <p>差集必须在来源分片生成前阻断，避免未支持类型进入 WMS 后才因引用或数量缺失失败。</p>
     *
     * @param context    来源扫描上下文
     * @param issues     预演问题
     * @param candidates 候选数量
     */
    private void inspectLegacyActionAdapterGap(MigrationSourceScanContext context,
                                               List<MigrationDryRunIssue> issues,
                                               Map<String, Long> candidates) {
        List<MigrationSourceScope> scopes = migrationDryRunMapper.selectLegacyActionScopes(
                context.sourceCutoffAt());
        List<MigrationSourceScope> unsupportedScopes = legacyBillAdapterRegistry.unsupportedScopes(scopes);
        long unsupportedRecords = unsupportedScopes.stream()
                .map(MigrationSourceScope::getRecordCount)
                .filter(count -> count != null && count > 0)
                .mapToLong(Long::longValue)
                .sum();
        candidates.put("LEGACY_ACTION_SOURCE_SCOPES", (long) scopes.size());
        candidates.put("UNSUPPORTED_LEGACY_ACTION_ROOTS", unsupportedRecords);
        addBlockingCount(issues, "SOURCE_BILL_TYPE_UNSUPPORTED", "ADAPTER_REGISTRY",
                SEVERITY_BLOCKING, unsupportedRecords,
                "按issue evidence中的sourceKind和billType补充固定适配器后重新预演");
    }

    private void validateRequest(MigrationDryRunRequest request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (request == null || request.getSourceCutoffAt() == null
                || request.getSourceSchemaVersion() == null
                || request.getSourceSchemaVersion().isBlank() || simpleUser == null
                || simpleUser.getUserId() == null || simpleUser.getUserId() <= 0) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 迁移接口固定执行全租户、全组织扫描，范围不由 token 或请求字段决定。
    }

    /**
     * 执行余额、冻结释放、绑定、出库和拣货适配器的只读预演。
     * 这些阶段分别对应 WMS 检查点 7、10、11、13、14，不能只在来源分片准备时才暴露问题。
     *
     * @param context    来源扫描上下文
     * @param issues     预演问题
     * @param candidates 候选数量
     */
    private MigrationSourceDryRunResult invokeLegacyFactAdapters(MigrationSourceScanContext context,
                                                                 List<MigrationDryRunIssue> issues,
                                                                 Map<String, Long> candidates) {
        MigrationSourceDryRunResult combined = new MigrationSourceDryRunResult();
        Set<MigrationSourceKind> factKinds = Set.of(MigrationSourceKind.LEGACY_BALANCE,
                MigrationSourceKind.LEGACY_FREEZE_RELEASE, MigrationSourceKind.LEGACY_BIND,
                MigrationSourceKind.LEGACY_OUTBOUND, MigrationSourceKind.LEGACY_PICKING);
        sourceStageAdapters.stream()
                .filter(adapter -> factKinds.contains(adapter.sourceKind()))
                .forEach(adapter -> {
                    long startTime = System.currentTimeMillis();
                    log.info("ERP历史迁移dry-run适配器开始，sourceKind={}", adapter.sourceKind());
                    MigrationSourceDryRunResult result = adapter.dryRun(context);
                    issues.addAll(result.getIssues());
                    candidates.putAll(result.getCandidateCounts());
                    combined.merge(result);
                    log.info("ERP历史迁移dry-run适配器完成，sourceKind={}，耗时={}ms",
                            adapter.sourceKind(), System.currentTimeMillis() - startTime);
                });
        return combined;
    }

    private void addBlockingCount(List<MigrationDryRunIssue> issues, String issueCode, String stageCode,
                                  int severity, long affectedCount, String repairHint) {
        if (affectedCount > 0) {
            addIssue(issues, issueCode, stageCode, severity, affectedCount, repairHint);
        }
    }

    private void addGuardCandidateIssue(List<MigrationDryRunIssue> issues, long candidateCount,
                                        String candidateCode, String skippedCode, String stageCode,
                                        String candidateHint) {
        if (candidateCount > 0) {
            addIssue(issues, candidateCode, stageCode, SEVERITY_WARNING, candidateCount, candidateHint);
            return;
        }
        addIssue(issues, skippedCode, stageCode, SEVERITY_INFO, 0L, "当前无活动保护来源，不生成保护目标");
    }

    private void addIssue(List<MigrationDryRunIssue> issues, String issueCode, String stageCode,
                          int severity, long affectedCount, String repairHint) {
        issues.add(new MigrationDryRunIssue(issueCode, stageCode, severity, affectedCount, repairHint));
    }
}

