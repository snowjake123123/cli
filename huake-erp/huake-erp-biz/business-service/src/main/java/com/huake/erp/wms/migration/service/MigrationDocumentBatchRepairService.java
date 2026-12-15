package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.MigrationDocumentBatchRepairMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.migration.model.DocumentRepairCompletedEvent;
import com.huake.erp.wms.migration.model.DocumentRepairData;
import com.huake.erp.wms.migration.model.DocumentRepairExecutionException;
import com.huake.erp.wms.migration.model.DocumentRepairPlan;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;
import static com.huake.erp.wms.migration.model.DocumentRepairData.rows;

/**
 * 统一任务内的 ERP 退货、调拨补修：有界游标、只读计划、来源预检摘要、CAS 与验后审计同事务。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
public class MigrationDocumentBatchRepairService {
    @Resource
    private MigrationDocumentBatchRepairMapper mapper;
    @Resource
    private InventoryRepairItemMapper itemMapper;
    @Resource
    private HistoricalInventoryRepairPersistService persistService;
    @Resource
    private MigrationDocumentRepairSourceService sourceService;
    @Resource
    private DocumentReturnRepairPlanner returnPlanner;
    @Resource
    private DocumentMixedReturnRepairPlanner mixedReturnPlanner;
    @Resource
    private DocumentSkuSnapshotRepairService snapshotRepairService;
    @Resource
    private DocumentTransferRepairPlanner transferPlanner;
    @Resource
    private DocumentTransferHistorySourceService transferHistorySourceService;
    @Resource
    private ApplicationEventPublisher publisher;
    @Resource
    private MigrationDigestService digestService;

    /**
     * 单页完成业务修订、验后核对、对象审计及游标原子提交；外层不能再次 acceptPage。
     *
     * @param task  已持久化领取的任务快照
     * @param scope 不可变范围，类型1按退货单ID，类型2按调拨出库单ID
     * @return 已在当前事务接受的页结果
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairBatchRespDto processPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        try {
            return processTransactionalPage(task, scope);
        } catch (RuntimeException exception) {
            // 事务完成回调确认回滚后才允许外层归类失败；提交异常不经过此包装。
            throw DocumentRepairExecutionException.observeRollback(exception);
        }
    }

    /**
     * 在声明式事务内完成计算、写入和审计；异常由代理回滚后传播。
     */
    private InventoryRepairBatchRespDto processTransactionalPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        long started = System.nanoTime();
        validate(task, scope);
        int step = scope.getSteps().get(task.getCurrentStep());
        log.info("ERP单据补修开始，taskId={}，type={}，step={}，cursor={}", task.getId(), task.getRepairType(), step, task.getCursorId());
        // 1. 所有本地数据循环外一次批量装载，扫描包括非空错误和半完成对象。
        List<Long> ids = page(task, scope, step);
        Map<String, List<Map<String, Object>>> data = load(task, ids, step);
        Map<Long, InventoryRepairItem> previews = previews(task, ids, step);
        Map<Long, List<Map<String, Object>>> sources = pageEvidence(task, data, scope, step);
        List<DocumentRepairPlan> plans = new ArrayList<>();
        for (Map<String, Object> target : data.get("targets")) {
            Map<String, List<Map<String, Object>>> local = forTarget(task, target, data, scope, step);
            plans.add(plan(task, target, local, previews, step, sources.get(id(target, "id"))));
        }
        snapshotRepairService.protectSharedSnapshots(plans);
        plans.forEach(plan -> plan.getItem().setAfterPayload(
                JSON.toJSONString(afterValues(plan), JSONWriter.Feature.WriteNulls)));
        // 2. 写入前重读全部本地来源，阻止预检后或计算期间发生的本地身份变化。
        List<DocumentRepairPlan> changes = plans.stream().filter(plan -> plan.getItem().getStatus() == 6).toList();
        if (task.getMode() == 1 && !changes.isEmpty()) {
            if (!Objects.equals(snapshot(data), snapshot(load(task, ids, step)))) {
                throw new IllegalStateException("REPAIR_LOCAL_SOURCE_CHANGED");
            }
            verifyAliasGuards(task, changes, data);
            resolveIds(changes);
            write(task, changes);
            Map<String, List<Map<String, Object>>> after = load(task, ids, step);
            verify(changes, after);
            verifyRows(snapshotRepairService.uniqueChanges(changes).stream().map(DocumentRepairChange::after).toList(),
                    after.getOrDefault("snapshotScopes", List.of()));
            verifyUnchanged(task.getRepairType() == 1
                            ? snapshotRepairService.normalized(data, snapshotRepairService.uniqueChanges(changes)) : data,
                    task.getRepairType() == 1 ? snapshotRepairService.normalized(after, List.of()) : after, changes);
            // 写后重新批量查询，不能复用写前实收或批次字典快照。
            Map<Long, Map<String, List<Map<String, Object>>>> afterLocals = new LinkedHashMap<>();
            for (DocumentRepairPlan plan : changes) {
                afterLocals.put(id(plan.getTarget(), "id"), normalizedLocal(task, plan.getTarget(), plan.getLocal()));
            }
            Map<Long, List<Map<String, Object>>> afterSources = pageSources(task, afterLocals, step);
            for (DocumentRepairPlan plan : changes) {
                List<Map<String, Object>> currentEvidence = new ArrayList<>(evidence(task, plan.getTarget(),
                        afterLocals.get(id(plan.getTarget(), "id")), step, afterSources));
                currentEvidence.addAll(aliasGuardRows(plan.getEvidence()));
                if (!Objects.equals(stableRows(plan.getEvidence()), stableRows(currentEvidence))) {
                    throw new IllegalStateException("REPAIR_REMOTE_SOURCE_CHANGED_DURING_WRITE");
                }
            }
            verifyAliasGuards(task, changes, data);
            Set<Long> countedSnapshots = new HashSet<>();
            for (DocumentRepairPlan plan : changes) {
                plan.getItem().setStatus(1);
                plan.getItem().setReasonCode("REPAIRED_AND_VERIFIED");
                plan.getItem().setAfterPayload(JSON.toJSONString(afterValues(plan), JSONWriter.Feature.WriteNulls));
                int shared = (int) plan.getSnapshotUpdates().stream()
                        .filter(change -> !countedSnapshots.add(id(change.before(), "id"))).count();
                plan.getItem().setUpdatedRows(changeCount(plan) - shared);
            }
        }
        // 3. 审计和游标加入本地业务事务，成功日志由 AFTER_COMMIT 监听器打印。
        InventoryRepairBatchRespDto result = new InventoryRepairBatchRespDto();
        result.setItems(plans.stream().map(DocumentRepairPlan::getItem).toList());
        result.setNextCursorId(ids.isEmpty() ? task.getCursorId() : ids.get(ids.size() - 1));
        result.setFinished(ids.size() < 100);
        Long taskId = task.getId();
        persistService.acceptPage(task, result, scope.getSteps());
        publisher.publishEvent(new DocumentRepairCompletedEvent(taskId, step, result.getItems(),
                (System.nanoTime() - started) / 1_000_000));
        return result;
    }

    private void validate(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || !Objects.equals(user.getTenantId(), task.getTenantId())
                || !Objects.equals(user.getOrgId(), task.getOrgId()) || !Objects.equals(scope.getOrgId(), task.getOrgId())
                || !Objects.equals(scope.getRepairType(), task.getRepairType()) || task.getStatus() != 1
                || !List.of(1, 2).contains(task.getRepairType()) || scope.getSteps() == null
                || task.getCurrentStep() < 0 || task.getCurrentStep() >= scope.getSteps().size()
                || !Boolean.TRUE.equals(scope.getAllOrg()) && (scope.getSkuPdIds() == null || scope.getSkuPdIds().isEmpty())
                && (scope.getBillIds() == null || scope.getBillIds().isEmpty())) {
            throw new IllegalArgumentException("REPAIR_SCOPE_INVALID");
        }
        int step = scope.getSteps().get(task.getCurrentStep());
        if (task.getRepairType() == 1 && !List.of(1, 2).contains(step) || task.getRepairType() == 2 && step != 1) {
            throw new IllegalArgumentException("REPAIR_STEP_INVALID");
        }
    }

    private List<Long> page(InventoryRepairTask task, InventoryRepairSubmitReqVo scope, int step) {
        if (task.getRepairType() == 2) {
            return mapper.pageTransfer(task, scope);
        }
        return step == 1 ? mapper.pageCompleted(task, scope) : mapper.pagePending(task, scope);
    }

    private Map<String, List<Map<String, Object>>> load(InventoryRepairTask task, List<Long> ids, int step) {
        Map<String, List<Map<String, Object>>> data = new LinkedHashMap<>();
        if (ids.isEmpty()) {
            data.put("targets", List.of());
            return data;
        }
        if (task.getRepairType() == 2) {
            data.put("targets", mapper.transferTargets(task, ids));
            data.put("details", mapper.transferDetails(task, ids));
            data.put("downstream", mapper.transferDownstream(task, ids));
            data.put("inboundDetails", mapper.transferInboundDetails(task, ids));
            data.put("drafts", mapper.transferDrafts(task, ids));
        } else {
            data.put("targets", step == 1 ? mapper.completedTargets(task, ids) : mapper.pendingTargets(task, ids));
            data.put("entries", mapper.returnEntries(task, ids));
            data.put("products", mapper.returnProducts(task, ids));
            data.put("skus", mapper.returnSkus(task, ids));
            data.put("batches", mapper.returnBatches(task, ids));
            data.put("scopes", mapper.saleScopes(task, ids));
            data.put("claims", mapper.returnClaims(task, ids));
            snapshotRepairService.load(data);
        }
        if (!Objects.equals(data.get("targets").stream().map(row -> id(row, "id")).toList(), ids)) {
            throw new IllegalStateException("REPAIR_CANDIDATE_CHANGED");
        }
        return data;
    }

    private Map<String, List<Map<String, Object>>> forTarget(InventoryRepairTask task, Map<String, Object> target,
                                                             Map<String, List<Map<String, Object>>> data, InventoryRepairSubmitReqVo scope, int step) {
        Long targetId = id(target, "id");
        Map<String, List<Map<String, Object>>> local = new LinkedHashMap<>();
        local.put("target", List.of(target));
        if (task.getRepairType() == 2) {
            local.put("details", selected(rows(data.get("details"), "orderId", targetId), scope));
            local.put("downstream", rows(data.get("downstream"), "sourceOrderId", targetId));
            Set<Long> downstreamIds = local.get("downstream").stream().map(row -> id(row, "id")).collect(Collectors.toSet());
            Set<Long> detailIds = local.get("details").stream().map(row -> id(row, "id")).collect(Collectors.toSet());
            local.put("inboundDetails", data.get("inboundDetails").stream()
                    .filter(row -> downstreamIds.contains(id(row, "orderId"))).toList());
            local.put("drafts", data.get("drafts").stream().filter(row -> downstreamIds.contains(id(row, "orderId"))
                    && detailIds.contains(id(row, "sourceDetailId"))).toList());
            return local;
        }
        local.put("entries", rows(data.get("entries"), "sourceBillId", targetId));
        local.put("products", selected(rows(data.get("products"), "billId", targetId), scope));
        local.put("skus", selected(rows(data.get("skus"), "billId", targetId), scope));
        Set<Long> scopedSkuRows = local.get("skus").stream().map(row -> id(row, "id")).collect(Collectors.toSet());
        // 批次自身 SKU 字段也可能错误，范围以已核实的源 SKU 行身份限定，不能将错误非空批次漏扫。
        local.put("batches", rows(data.get("batches"), "billId", targetId).stream()
                .filter(row -> scopedSkuRows.contains(id(row, "skuRowId"))).toList());
        local.put("scopes", rows(data.get("scopes"), "targetId", targetId));
        local.put("claims", rows(data.get("claims"), "targetId", targetId));
        local.put("claimsOverflow", data.get("claims").size() > 10000
                ? List.of(Map.of("overflow", true)) : List.of());
        if (step == 1 && !mixedReturnPlanner.isMixed(local)) {
            Set<Long> completedIds = local.get("entries").stream().filter(row -> Objects.equals(id(row, "billStatus"), 3L))
                    .map(row -> id(row, "id")).collect(Collectors.toSet());
            Set<Long> completedSnapshots = local.get("products").stream().filter(row -> completedIds.contains(id(row, "orderId")))
                    .map(row -> id(row, "skuSnapshotId")).collect(Collectors.toSet());
            local.put("skus", local.get("skus").stream().filter(row -> completedSnapshots.contains(id(row, "skuSnapshotId"))).toList());
            local.put("products", local.get("products").stream()
                    .filter(row -> completedIds.contains(id(row, "orderId"))).toList());
            Set<Long> skuRowIds = local.get("skus").stream().map(row -> id(row, "id")).collect(Collectors.toSet());
            local.put("batches", local.get("batches").stream().filter(row -> skuRowIds.contains(id(row, "skuRowId"))).toList());
        }
        snapshotRepairService.select(data, local);
        return local;
    }

    private List<Map<String, Object>> selected(List<Map<String, Object>> rows, InventoryRepairSubmitReqVo scope) {
        return scope.getSkuPdIds() == null || scope.getSkuPdIds().isEmpty() ? rows
                : rows.stream().filter(row -> scope.getSkuPdIds().contains(id(row, "skuPdId"))).toList();
    }

    private Map<Long, InventoryRepairItem> previews(InventoryRepairTask task, List<Long> ids, int step) {
        if (task.getMode() == 0 || ids.isEmpty()) {
            return Map.of();
        }
        return itemMapper.selectList(new LambdaQueryWrapper<InventoryRepairItem>()
                        // 预检比对仅使用对象身份、状态和摘要，避免读取不参与校验的大段审计快照。
                        .select(InventoryRepairItem::getTargetId, InventoryRepairItem::getStatus, InventoryRepairItem::getEvidenceDigest)
                        .eq(InventoryRepairItem::getTaskId, task.getPrecheckTaskId()).eq(InventoryRepairItem::getStep, step)
                        .eq(InventoryRepairItem::getTenantId, task.getTenantId()).eq(InventoryRepairItem::getOrgId, task.getOrgId())
                        .eq(InventoryRepairItem::getDeleteFlag, 0).in(InventoryRepairItem::getTargetId, ids)).stream()
                .collect(Collectors.toMap(InventoryRepairItem::getTargetId, Function.identity()));
    }

    private DocumentRepairPlan plan(InventoryRepairTask task, Map<String, Object> target,
                                    Map<String, List<Map<String, Object>>> local, Map<Long, InventoryRepairItem> previews, int step,
                                    List<Map<String, Object>> evidence) {
        InventoryRepairItemRespDto item = new InventoryRepairItemRespDto();
        item.setTargetId(id(target, "id"));
        item.setStep(step);
        String localSnapshot = snapshot(local);
        item.setBeforePayload(localSnapshot);
        item.setUpdatedRows(0);
        item.setEvidenceDigest(digestService.digestPayload(localSnapshot));
        DocumentRepairPlan plan;
        try {
            if (evidence.size() == 1 && evidence.get(0).containsKey("sourceLoadError")) {
                throw new IllegalStateException(Objects.toString(evidence.get(0).get("sourceLoadError")));
            }
            List<DocumentRepairChange> snapshots = task.getRepairType() == 1
                    ? snapshotRepairService.changes(target, local) : List.of();
            Map<String, List<Map<String, Object>>> normalized = task.getRepairType() == 1
                    ? snapshotRepairService.normalized(local, snapshots) : local;
            item.setBeforePayload(JSON.toJSONString(Map.of("local", JSON.parse(localSnapshot),
                    "evidence", DocumentRepairData.canonical(evidence))));
            item.setEvidenceDigest(digestService.digestPayload(localSnapshot + stableRows(evidence)));
            plan = task.getRepairType() == 2 ? transferPlanner.plan(target, local, evidence)
                    : mixedReturnPlanner.isMixed(normalized) ? mixedReturnPlanner.plan(target, normalized, evidence)
                    : step == 1 ? returnPlanner.completed(target, normalized, evidence) : returnPlanner.pending(target, normalized, evidence);
            plan.setSnapshotUpdates(snapshots);
            describeChanges(plan);
            item.setStatus(changeCount(plan) == 0 ? 2 : 6);
            item.setReasonCode(item.getStatus() == 2 ? "ALREADY_CORRECT" : "PREVIEW_DIFFERENCE");
            item.setAfterPayload(JSON.toJSONString(afterValues(plan), JSONWriter.Feature.WriteNulls));
            if (task.getMode() == 1 && item.getStatus() == 6) {
                InventoryRepairItem preview = previews.get(item.getTargetId());
                if (preview == null || !List.of(2, 6).contains(preview.getStatus())
                        || !Objects.equals(preview.getEvidenceDigest(), item.getEvidenceDigest())) {
                    item.setStatus(3);
                    item.setReasonCode("REPAIR_PRECHECK_OR_SOURCE_CHANGED");
                    plan.getIssues().add(DocumentRepairDiagnostics.issue("REPAIR_PRECHECK_OR_SOURCE_CHANGED", target,
                            "evidenceDigest", preview == null ? null : preview.getEvidenceDigest(), item.getEvidenceDigest(),
                            "执行来源与成功预检不一致，已阻塞整单；重新预检后再执行。"));
                }
            }
        } catch (IllegalStateException exception) {
            plan = new DocumentRepairPlan();
            item.setStatus(3);
            item.setReasonCode(exception.getMessage());
            DocumentRepairDiagnostics.capture(plan.getIssues(), exception, target, "sourceEvidence", evidence);
            DocumentRepairDiagnostics.dependent(plan.getIssues(), target, "writeAndPostcheck");
        }
        item.setAfterPayload(JSON.toJSONString(afterValues(plan), JSONWriter.Feature.WriteNulls));
        plan.setItem(item);
        plan.setEvidence(evidence);
        plan.setLocal(local);
        plan.setTarget(target);
        return plan;
    }

    /**
     * 先取得整页来源，仅对确需空批次换键的对象批量读取提交历史，避免循环查询Saga。
     */
    private Map<Long, List<Map<String, Object>>> pageEvidence(InventoryRepairTask task,
                                                              Map<String, List<Map<String, Object>>> data, InventoryRepairSubmitReqVo scope, int step) {
        Map<Long, List<Map<String, Object>>> result = new LinkedHashMap<>();
        Map<Long, Map<String, List<Map<String, Object>>>> locals = new LinkedHashMap<>();
        List<Long> aliasEntries = new ArrayList<>();
        // 1. 先完成本地身份解析，领域阻塞仍落回原对象，远程未知继续阻断整页。
        for (Map<String, Object> target : data.get("targets")) {
            Long targetId = id(target, "id");
            try {
                locals.put(targetId, normalizedLocal(task, target, forTarget(task, target, data, scope, step)));
            } catch (IllegalStateException exception) {
                result.put(targetId, sourceFailure(task, targetId, exception));
            }
        }
        // 2. 整页实收和批次字典先查询一次，逐单仅拆分事实与计算可退候选。
        Map<Long, List<Map<String, Object>>> sources = pageSources(task, locals, step);
        for (Map<String, Object> target : data.get("targets")) {
            Long targetId = id(target, "id");
            if (!locals.containsKey(targetId)) {
                continue;
            }
            try {
                Map<String, List<Map<String, Object>>> local = locals.get(targetId);
                List<Map<String, Object>> facts = new ArrayList<>(evidence(task, target, local, step, sources));
                result.put(targetId, facts);
                if (task.getRepairType() == 1 && step == 2 && !mixedReturnPlanner.isMixed(local)
                        && returnPlanner.requiresEmptyBatchAlias(local, facts)) {
                    local.get("entries").forEach(entry -> aliasEntries.add(id(entry, "id")));
                }
            } catch (IllegalStateException exception) {
                result.put(targetId, sourceFailure(task, targetId, exception));
            }
        }
        for (Map<String, Object> guard : loadAliasGuards(task, data, aliasEntries)) {
            List<Map<String, Object>> facts = result.get(id(guard, "sourceBillId"));
            if (facts == null) {
                throw new IllegalStateException("SALE_RETURN_ALIAS_REQUEST_SOURCE_CHANGED");
            }
            facts.add(guard);
        }
        return result;
    }

    /**
     * 暂存给原对象诊断边界；未定义错误仍由plan抛出，不转换成可写计划。
     */
    private List<Map<String, Object>> sourceFailure(InventoryRepairTask task, Long targetId, IllegalStateException exception) {
        String code = Objects.toString(exception.getMessage(), "REPAIR_SOURCE_LOAD_FAILED");
        log.warn("单据补修来源查询未通过，taskId={}，targetId={}，code={}", task.getId(), targetId, code, exception);
        return new ArrayList<>(List.of(Map.of("sourceLoadError", code)));
    }

    /**
     * 单次取证阶段先规范本地产品身份，不缓存到下一次取证阶段。
     */
    private Map<String, List<Map<String, Object>>> normalizedLocal(InventoryRepairTask task, Map<String, Object> target,
                                                                   Map<String, List<Map<String, Object>>> local) {
        return task.getRepairType() == 2 ? local
                : snapshotRepairService.normalized(local, snapshotRepairService.changes(target, local));
    }

    /**
     * 将同一组织、同一时点的来源请求聚合；不同单据的分配及历史保护仍遵守原契约。
     */
    private Map<Long, List<Map<String, Object>>> pageSources(InventoryRepairTask task,
                                                             Map<Long, Map<String, List<Map<String, Object>>>> locals, int step) {
        if (task.getRepairType() == 2) {
            List<Map<String, Object>> targets = locals.values().stream().map(local -> local.get("target").get(0)).toList();
            Map<Long, List<Map<String, Object>>> details = new LinkedHashMap<>();
            locals.forEach((targetId, local) -> details.put(targetId, local.get("details")));
            return transferHistorySourceService.enrich(task, locals, sourceService.transferPage(task, targets, details));
        }
        List<Map<String, Object>> entries = new ArrayList<>();
        Map<Long, List<Map<String, Object>>> products = new LinkedHashMap<>();
        for (Map<String, List<Map<String, Object>>> local : locals.values()) {
            boolean mixed = mixedReturnPlanner.isMixed(local);
            if (step == 2 && !mixed) {
                continue;
            }
            for (Map<String, Object> entry : local.get("entries")) {
                if (mixed || Objects.equals(id(entry, "billStatus"), 3L)) {
                    Long entryId = id(entry, "id");
                    entries.add(entry);
                    products.put(entryId, rows(local.get("products"), "orderId", entryId));
                }
            }
        }
        return sourceService.completedPage(task, entries, products);
    }

    /**
     * 全部入库历史一次批量读取，随后仅对确证未发请求的入库单查询原始实收。
     */
    private List<Map<String, Object>> loadAliasGuards(InventoryRepairTask task,
                                                      Map<String, List<Map<String, Object>>> data, List<Long> entryIds) {
        if (entryIds.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> guards = mapper.returnAliasGuards(task, entryIds.stream().distinct().toList());
        Set<Long> billIds = guards.stream().map(row -> id(row, "sourceBillId")).collect(Collectors.toSet());
        List<Map<String, Object>> products = new ArrayList<>();
        for (Map<String, Object> target : data.get("targets")) {
            if (billIds.contains(id(target, "id"))) {
                Map<String, List<Map<String, Object>>> local = new LinkedHashMap<>(data);
                local.put("products", rows(data.get("products"), "billId", id(target, "id")));
                local.put("skus", rows(data.get("skus"), "billId", id(target, "id")));
                local.put("batches", rows(data.get("batches"), "billId", id(target, "id")));
                snapshotRepairService.select(data, local);
                products.addAll(snapshotRepairService.normalized(local,
                        snapshotRepairService.changes(target, local)).get("products"));
            }
        }
        return sourceService.pendingAliasGuards(task, guards, products);
    }

    /**
     * 写入前后再次读取同一保护范围，未知请求、提交历史及原始实收变化使整页回滚。
     */
    private void verifyAliasGuards(InventoryRepairTask task, List<DocumentRepairPlan> plans,
                                   Map<String, List<Map<String, Object>>> data) {
        List<Map<String, Object>> expected = plans.stream().flatMap(plan -> aliasGuardRows(plan.getEvidence()).stream()).toList();
        List<Long> ids = expected.stream().map(row -> id(row, "id")).toList();
        if (!Objects.equals(stableRows(expected), stableRows(loadAliasGuards(task, data, ids)))) {
            throw new IllegalStateException("SALE_RETURN_ALIAS_REQUEST_SOURCE_CHANGED");
        }
    }

    /**
     * 保护证据与销售可退候选分开投影；二者共同进入原有预检和执行摘要。
     */
    private List<Map<String, Object>> aliasGuardRows(List<Map<String, Object>> evidence) {
        return evidence.stream().filter(row -> Objects.equals(row.get("evidenceKind"), "emptyBatchAliasGuard")).toList();
    }

    private List<Map<String, Object>> evidence(InventoryRepairTask task, Map<String, Object> target,
                                               Map<String, List<Map<String, Object>>> local, int step, Map<Long, List<Map<String, Object>>> sources) {
        if (task.getRepairType() == 2) {
            return sources.get(id(target, "id"));
        }
        boolean mixed = mixedReturnPlanner.isMixed(local);
        if (step == 2 && !mixed) {
            return sourceService.pending(task, target, local.get("skus"), local.get("scopes"));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> entry : local.get("entries")) {
            if (mixed || Objects.equals(id(entry, "billStatus"), 3L)) {
                result.addAll(sources.get(id(entry, "id")));
            }
        }
        if (mixed) {
            result.forEach(row -> row.put("evidenceKind", "receipt"));
            List<Map<String, Object>> candidates = sourceService.pending(task, target, local.get("skus"), local.get("scopes"));
            candidates.forEach(row -> row.put("evidenceKind", "candidate"));
            result.addAll(candidates);
        }
        return result;
    }

    private void resolveIds(List<DocumentRepairPlan> plans) {
        for (DocumentRepairPlan plan : plans) {
            Map<String, Long> batchIds = new LinkedHashMap<>();
            for (Map<String, Object> row : plan.getBatchInserts()) {
                // 下游来源字段需要引用尚未插入的批次行，因此在统一批量写入前生成主键。
                row.put("id", IdWorker.getId());
                batchIds.put(row.get("skuRowId") + ":" + row.get("batchKey"), id(row, "id"));
            }
            for (DocumentRepairChange change : plan.getProductUpdates()) {
                if (change.after().containsKey("batchRef") && change.after().get("sourceBatchId") == null) {
                    Long batchId = batchIds.get(Objects.toString(change.after().get("batchRef")));
                    if (batchId == null) {
                        throw new IllegalStateException("REPAIR_SOURCE_BATCH_REFERENCE_UNRESOLVED");
                    }
                    change.after().put("sourceBatchId", batchId);
                }
            }
            for (Map<String, Object> source : plan.getCompletedProductSources()) {
                if (source.get("sourceBatchId") == null) {
                    Long batchId = batchIds.get(Objects.toString(source.get("batchRef")));
                    if (batchId == null) {
                        throw new IllegalStateException("REPAIR_SOURCE_BATCH_REFERENCE_UNRESOLVED");
                    }
                    source.put("sourceBatchId", batchId);
                }
            }
            for (Map<String, Object> row : plan.getTransferInserts()) {
                // 批量插入前审计和验后需要稳定主键，沿用 ASSIGN_ID 的雪花生成器。
                row.put("id", IdWorker.getId());
            }
        }
    }

    private void write(InventoryRepairTask task, List<DocumentRepairPlan> plans) {
        snapshotRepairService.write(task, snapshotRepairService.uniqueChanges(plans));
        List<Map<String, Object>> batchInserts = plans.stream().flatMap(plan -> plan.getBatchInserts().stream()).toList();
        List<DocumentRepairChange> batchUpdates = plans.stream().flatMap(plan -> plan.getBatchUpdates().stream()).toList();
        List<DocumentRepairChange> productUpdates = plans.stream().flatMap(plan -> plan.getProductUpdates().stream()).toList();
        List<DocumentRepairChange> transferUpdates = plans.stream().flatMap(plan -> plan.getTransferUpdates().stream()).toList();
        List<DocumentRepairChange> inboundUpdates = plans.stream().flatMap(plan -> plan.getTransferInboundUpdates().stream()).toList();
        List<Map<String, Object>> transferInserts = plans.stream().flatMap(plan -> plan.getTransferInserts().stream()).toList();
        List<Map<String, Object>> drafts = plans.stream().flatMap(plan -> plan.getDrafts().stream()).toList();
        if (!batchInserts.isEmpty() && mapper.insertBatches(task, batchInserts) != batchInserts.size()
                || !batchUpdates.isEmpty() && mapper.updateBatches(task, batchUpdates) != batchUpdates.size()
                || !productUpdates.isEmpty() && mapper.updateProducts(task, productUpdates) != productUpdates.size()
                || !transferUpdates.isEmpty() && mapper.updateTransfers(task, transferUpdates) != transferUpdates.size()
                || !inboundUpdates.isEmpty() && mapper.updateTransferInbounds(task, inboundUpdates) != inboundUpdates.size()
                || !transferInserts.isEmpty() && mapper.insertTransfers(task, transferInserts) != transferInserts.size()
                || !drafts.isEmpty() && mapper.deleteDrafts(task, drafts) != drafts.size()) {
            throw new IllegalStateException("REPAIR_BUSINESS_CAS_FAILED");
        }
    }

    private void verify(List<DocumentRepairPlan> plans, Map<String, List<Map<String, Object>>> after) {
        for (DocumentRepairPlan plan : plans) {
            verifyRows(plan.getBatchInserts(), after.getOrDefault("batches", List.of()));
            verifyRows(plan.getBatchUpdates().stream().map(DocumentRepairChange::after).toList(), after.getOrDefault("batches", List.of()));
            verifyRows(plan.getProductUpdates().stream().map(DocumentRepairChange::after).toList(), after.getOrDefault("products", List.of()));
            verifyCompletedSources(plan, after);
            verifyRows(plan.getTransferInserts(), after.getOrDefault("details", List.of()));
            verifyRows(plan.getTransferUpdates().stream().map(DocumentRepairChange::after).toList(), after.getOrDefault("details", List.of()));
            verifyRows(plan.getTransferInboundUpdates().stream().map(DocumentRepairChange::after).toList(),
                    after.getOrDefault("inboundDetails", List.of()));
            Set<Long> remainingDrafts = after.getOrDefault("drafts", List.of()).stream().map(row -> id(row, "id")).collect(Collectors.toSet());
            if (plan.getDrafts().stream().anyMatch(row -> remainingDrafts.contains(id(row, "id")))) {
                throw new IllegalStateException("REPAIR_DRAFT_POSTCHECK_FAILED");
            }
        }
    }

    /**
     * 实收关系无需另建副本表；提交前验证补出的批次及原产品执行锚，远端原事实另做全量重读。
     */
    private void verifyCompletedSources(DocumentRepairPlan plan, Map<String, List<Map<String, Object>>> after) {
        for (Map<String, Object> source : plan.getCompletedProductSources()) {
            List<Map<String, Object>> batches = rows(after.getOrDefault("batches", List.of()),
                    "id", id(source, "sourceBatchId"));
            List<Map<String, Object>> products = rows(after.getOrDefault("products", List.of()),
                    "id", id(source, "productId"));
            if (batches.size() != 1 || products.size() != 1
                    || !Objects.equals(id(products.get(0), "parentStatus"), 3L)
                    || !DocumentRepairData.same(batches.get(0), source, List.of("skuRowId", "batchKey", "pdId", "skuPdId",
                    "systemBatchNo", "systemBatchType", "externalBatchNo", "productionDate", "expiryDate"))
                    || DocumentRepairData.quantity(batches.get(0)).compareTo(DocumentRepairData.quantity(source)) < 0) {
                throw new IllegalStateException("REPAIR_BUSINESS_POSTCHECK_FAILED");
            }
        }
    }

    /**
     * 写后只允许计划明确列出的业务字段变化，其余父状态、来源行、对象数量必须保持不变。
     */
    private void verifyUnchanged(Map<String, List<Map<String, Object>>> before,
                                 Map<String, List<Map<String, Object>>> after, List<DocumentRepairPlan> plans) {
        Map<String, Set<Long>> changed = new LinkedHashMap<>();
        changed.put("batches", plans.stream().flatMap(plan -> plan.getBatchUpdates().stream())
                .map(change -> id(change.before(), "id")).collect(Collectors.toSet()));
        changed.put("products", plans.stream().flatMap(plan -> plan.getProductUpdates().stream())
                .map(change -> id(change.before(), "id")).collect(Collectors.toSet()));
        changed.put("details", plans.stream().flatMap(plan -> plan.getTransferUpdates().stream())
                .map(change -> id(change.before(), "id")).collect(Collectors.toSet()));
        changed.put("inboundDetails", plans.stream().flatMap(plan -> plan.getTransferInboundUpdates().stream())
                .map(change -> id(change.before(), "id")).collect(Collectors.toSet()));
        changed.put("drafts", plans.stream().flatMap(plan -> plan.getDrafts().stream())
                .map(row -> id(row, "id")).collect(Collectors.toSet()));
        Map<String, Long> delta = Map.of("batches", plans.stream().mapToLong(plan -> plan.getBatchInserts().size()).sum(),
                "details", plans.stream().mapToLong(plan -> plan.getTransferInserts().size()).sum(),
                "drafts", -plans.stream().mapToLong(plan -> plan.getDrafts().size()).sum());
        for (Map.Entry<String, List<Map<String, Object>>> entry : before.entrySet()) {
            String key = entry.getKey();
            List<Map<String, Object>> current = after.get(key);
            if (key.equals("claims")) {
                DocumentReturnClaimsVerifier.verify(before, current, plans);
                continue;
            }
            if (key.equals("snapshotReferences")) {
                verifyReferences(entry.getValue(), current, plans);
                continue;
            }
            if (current == null || current.size() != entry.getValue().size() + delta.getOrDefault(key, 0L)) {
                throw new IllegalStateException("REPAIR_POSTCHECK_OBJECT_SET_CHANGED");
            }
            // scopes 等只读来源没有统一 id，直接核对整组，不能对空不可变集调用 contains(null)。
            if (!changed.containsKey(key)) {
                if (!Objects.equals(DocumentRepairData.canonical(entry.getValue()), DocumentRepairData.canonical(current))) {
                    throw new IllegalStateException("REPAIR_POSTCHECK_UNRELATED_FIELDS_CHANGED");
                }
                continue;
            }
            Set<Long> allowed = changed.get(key);
            List<Map<String, Object>> untouchedBefore = entry.getValue().stream()
                    .filter(row -> !allowed.contains(id(row, "id"))).toList();
            Set<Long> originalIds = untouchedBefore.stream().map(row -> id(row, "id")).collect(Collectors.toSet());
            List<Map<String, Object>> untouchedAfter = current.stream()
                    .filter(row -> originalIds.contains(id(row, "id"))).toList();
            if (!Objects.equals(DocumentRepairData.canonical(untouchedBefore), DocumentRepairData.canonical(untouchedAfter))) {
                throw new IllegalStateException("REPAIR_POSTCHECK_UNRELATED_FIELDS_CHANGED");
            }
        }
    }

    /**
     * 反向引用仅允许本页已独立验后的入库产品来源变化，其余完整行指纹保持不变。
     */
    private void verifyReferences(List<Map<String, Object>> before, List<Map<String, Object>> after,
                                  List<DocumentRepairPlan> plans) {
        Set<Long> products = plans.stream().flatMap(plan -> plan.getProductUpdates().stream())
                .map(change -> id(change.before(), "id")).collect(Collectors.toSet());
        if (after == null || before.size() != after.size()) {
            throw new IllegalStateException("REPAIR_POSTCHECK_OBJECT_SET_CHANGED");
        }
        List<Map<String, Object>> original = before.stream().filter(row ->
                !Objects.equals(row.get("refTable"), "wms_sale_return_entry_product")
                        || !products.contains(id(row, "refId"))).toList();
        List<Map<String, Object>> current = after.stream().filter(row ->
                !Objects.equals(row.get("refTable"), "wms_sale_return_entry_product")
                        || !products.contains(id(row, "refId"))).toList();
        if (!Objects.equals(DocumentRepairData.canonical(original), DocumentRepairData.canonical(current))) {
            throw new IllegalStateException("REPAIR_POSTCHECK_UNRELATED_FIELDS_CHANGED");
        }
    }

    private void verifyRows(List<Map<String, Object>> wanted, List<Map<String, Object>> actual) {
        for (Map<String, Object> expected : wanted) {
            List<Map<String, Object>> matches = rows(actual, "id", id(expected, "id"));
            List<String> keys = expected.keySet().stream().filter(key -> !Objects.equals(key, "batchRef")
                    && !Objects.equals(key, "productName")).toList();
            if (matches.size() != 1 || !DocumentRepairData.same(matches.get(0), expected, keys)) {
                throw new IllegalStateException("REPAIR_BUSINESS_POSTCHECK_FAILED");
            }
        }
    }

    private int changeCount(DocumentRepairPlan plan) {
        return plan.getSnapshotUpdates().size() + plan.getBatchInserts().size() + plan.getBatchUpdates().size() + plan.getProductUpdates().size()
                + plan.getTransferUpdates().size() + plan.getTransferInboundUpdates().size()
                + plan.getTransferInserts().size() + plan.getDrafts().size();
    }

    /**
     * 记录实际计划字段差异，成功验后继续保留；正确跳过不生成占位问题。
     */
    private void describeChanges(DocumentRepairPlan plan) {
        describeUpdates(plan, "skuSnapshot", plan.getSnapshotUpdates());
        describeUpdates(plan, "returnBatch", plan.getBatchUpdates());
        describeUpdates(plan, "returnProduct", plan.getProductUpdates());
        describeUpdates(plan, "transferDetail", plan.getTransferUpdates());
        describeUpdates(plan, "transferInboundDetail", plan.getTransferInboundUpdates());
        describeInserts(plan, "returnBatch", plan.getBatchInserts());
        describeInserts(plan, "transferDetail", plan.getTransferInserts());
        for (Map<String, Object> draft : plan.getDrafts()) {
            plan.getIssues().add(DocumentRepairDiagnostics.issue("REPAIR_STALE_DRAFT", draft,
                    "downstreamDraft", draft, null, "整单重建验后通过时，在同一事务清理该未提交草稿。"));
        }
    }

    private void describeUpdates(DocumentRepairPlan plan, String kind, List<DocumentRepairChange> changes) {
        for (DocumentRepairChange change : changes) {
            for (String field : change.after().keySet()) {
                if (!List.of("id", "version", "batchRef", "parentStatus", "parentUpdateTime").contains(field)
                        && !DocumentRepairData.same(change.before(), change.after(), List.of(field))) {
                    plan.getIssues().add(DocumentRepairDiagnostics.issue("REPAIR_FIELD_DIFFERENCE", change.before(),
                            kind + "." + field, change.before().get(field), change.after().get(field),
                            "依据当前完整事实纠正该字段；执行使用原值条件并在提交前核验。"));
                }
            }
        }
    }

    private void describeInserts(DocumentRepairPlan plan, String kind, List<Map<String, Object>> inserts) {
        for (Map<String, Object> row : inserts) {
            plan.getIssues().add(DocumentRepairDiagnostics.issue("REPAIR_MISSING_DOCUMENT_ROW", row,
                    kind, null, new LinkedHashMap<>(row), "完整事实证明目标行缺失，执行时补建并核验直接引用。"));
        }
    }

    private Map<String, Object> afterValues(DocumentRepairPlan plan) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("snapshotUpdates", plan.getSnapshotUpdates().stream().map(DocumentRepairChange::after).toList());
        value.put("batchInserts", plan.getBatchInserts());
        value.put("batchUpdates", plan.getBatchUpdates().stream().map(DocumentRepairChange::after).toList());
        value.put("productUpdates", plan.getProductUpdates().stream().map(DocumentRepairChange::after).toList());
        value.put("completedProductSources", plan.getCompletedProductSources());
        value.put("transferUpdates", plan.getTransferUpdates().stream().map(DocumentRepairChange::after).toList());
        value.put("transferInboundUpdates", plan.getTransferInboundUpdates().stream().map(DocumentRepairChange::after).toList());
        value.put("transferInserts", plan.getTransferInserts());
        value.put("deletedDrafts", plan.getDrafts());
        value.put("issues", plan.getIssues());
        return value;
    }

    private String snapshot(Map<String, List<Map<String, Object>>> data) {
        Map<String, Object> result = new LinkedHashMap<>();
        data.forEach((key, value) -> result.put(key, DocumentRepairData.canonical(value)));
        return JSON.toJSONString(result);
    }

    private String stableRows(List<Map<String, Object>> rows) {
        return DocumentRepairData.canonical(rows).stream().map(JSON::toJSONString).sorted().collect(Collectors.joining("|"));
    }
}
