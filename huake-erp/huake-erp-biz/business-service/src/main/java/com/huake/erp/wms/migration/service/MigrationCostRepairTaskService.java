package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.wms.api.dto.migration.AlgorithmCostRepairReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostRepairFactsRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.MigrationCostRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.MigrationCostRepairCompletedEvent;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 统一任务类型6/7的ERP本地原子执行器，复用统一审计及游标，不触发迁移或Saga。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationCostRepairTaskService {
    private final MigrationCostRepairTaskMapper mapper;
    private final InventoryRepairItemMapper itemMapper;
    private final MigrationWmsClient wmsClient;
    private final MigrationSpecialCostRepairPlanner specialPlanner;
    private final MigrationHistoricalCostEvidencePlanner historicalPlanner;
    private final HistoricalInventoryRepairPersistService persistService;
    @Resource
    private ApplicationEventPublisher events;
    @Resource
    private MigrationDigestService digestService;
    @Resource
    private MigrationOwnershipSourceRepairService ownershipSourceService;
    @Resource
    private MigrationAlgorithmCostRepairPlanner algorithmPlanner;
    @Resource
    private MigrationAlgorithmCostRepairDelivery algorithmDelivery;
    @Resource
    private MigrationDisplayCostAuditService displayCostAuditService;
    @Resource
    private MigrationCostFrozenResultService frozenResultService;

    /**
     * 处理一页；业务更新、验后检查、对象审计、任务游标必须同一事务提交。
     *
     * @param task  已领取的任务快照
     * @param scope 不可变明确范围
     * @return 已持久化页；调用方不得再次acceptPage
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairBatchRespDto processPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        return processPage(task, scope, false);
    }

    /**
     * 停止后只归集WMS已确认的原算法页，不派发新的远程订正。
     *
     * @param task 原已领取任务
     * @param scope 固化类型6阶段2范围
     * @return 与本地业务原子提交的原页审计
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InventoryRepairBatchRespDto acceptKnownAlgorithmPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        if (!algorithmPage(task, scope)) {
            throw new IllegalArgumentException("REPAIR_SCOPE_INVALID");
        }
        return processPage(task, scope, true);
    }

    /**
     * 沿原持久化意图核对或永久取消WMS命令；调用方持任务执行锁并切换原认证身份。
     *
     * @param task 原在途算法页
     * @return 是否已有WMS提交结果需要归集
     */
    public boolean sealStoppedAlgorithmPage(InventoryRepairTask task) {
        return algorithmDelivery.sealStopped(task);
    }

    private InventoryRepairBatchRespDto processPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope, boolean receiptOnly) {
        long started = System.currentTimeMillis();
        validate(task, scope);
        if (task.getMode() == 1 && algorithmPage(task, scope)) {
            // 旧改价命令不能被新策略重解释；新保金额命令沿原意图恢复。
            algorithmDelivery.requireAmountPreservingIntent(task);
        }
        log.info("开始成本补修页，task={}，type={}，mode={}，cursor={}",
                task.getId(), task.getRepairType(), task.getMode(), task.getCursorId());
        // 1. 一次读取有界候选及完整来源组事实；所有对象先计划后统一写入。
        long readStartedAt = System.nanoTime();
        List<JSONObject> snapshots = task.getRepairType() == 6 ? specialSnapshots(task, scope) : historicalSnapshots(task, scope);
        long snapshotsReadAt = System.nanoTime();
        List<MigrationCostRepairPlan> plans = snapshots.stream().map(snapshot -> plan(task, scope, snapshot)).toList();
        reconcileSourceUpdates(plans);
        long plannedAt = System.nanoTime();
        if (task.getMode() == 1) {
            checkPrecheck(task, plans);
            // 2. 跨服务只读事实临提交前重读；发生任何变化整页回滚，不复用旧来源。
            if (plans.stream().anyMatch(row -> row.getResult().getStatus() == 6)
                    && !digestService.digest(snapshots).equals(digestService.digest(task.getRepairType() == 6
                    ? specialSnapshots(task, scope) : historicalSnapshots(task, scope)))) {
                throw new IllegalStateException("REPAIR_COST_SOURCE_CHANGED");
            }
            if (algorithmPage(task, scope) && !receiptOnly) {
                // 历史展示差异只补不可变观测审计，不以此宣告金融组修复完成。
                displayCostAuditService.appendHistorical(snapshots);
            }
            AlgorithmCostRepairReqDto algorithmRequest = algorithmPage(task, scope)
                    ? algorithmDelivery.deliver(task, snapshots, plans, receiptOnly) : null;
            apply(task, plans);
            verify(task, scope, plans, snapshots);
            algorithmDelivery.confirm(algorithmRequest);
        }
        long executionVerifiedAt = System.nanoTime();
        // 3. 与本地业务写入同事务保存审计及游标；日志只能在提交后输出。
        InventoryRepairBatchRespDto response = new InventoryRepairBatchRespDto();
        response.setItems(plans.stream().map(MigrationCostRepairPlan::getResult).toList());
        response.setFinished(plans.size() < 100);
        response.setNextCursorId(plans.stream().map(row -> row.getResult().getTargetId()).max(Long::compareTo)
                .orElse(task.getCursorId()));
        persistService.acceptPage(task, response, scope.getSteps());
        long persistedAt = System.nanoTime();
        // 分段只记录毫秒数；通过提交后事件输出，不将事务内完成误报为已提交。
        events.publishEvent(new MigrationCostRepairCompletedEvent(task.getId(), response.getItems(), System.currentTimeMillis() - started,
                Map.of("read", (snapshotsReadAt - readStartedAt) / 1_000_000,
                        "plan", (plannedAt - snapshotsReadAt) / 1_000_000,
                        "executeVerify", (executionVerifiedAt - plannedAt) / 1_000_000,
                        "auditPersist", (persistedAt - executionVerifiedAt) / 1_000_000)));
        return response;
    }

    private void validate(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        var user = SecurityUtil.getSimpleUser();
        if (!Objects.equals(user.getTenantId(), task.getTenantId()) || !Objects.equals(user.getOrgId(), task.getOrgId())
                || !List.of(6, 7).contains(task.getRepairType()) || !List.of(0, 1).contains(task.getMode())
                || !(List.of(1).equals(scope.getSteps()) || algorithmPage(task, scope))
                || task.getStatus() != 1 || task.getCursorId() == null
                || task.getCursorId() < 0 || !Boolean.TRUE.equals(scope.getAllOrg())
                && (scope.getSkuPdIds() == null || scope.getSkuPdIds().isEmpty())
                && (scope.getBillIds() == null || scope.getBillIds().isEmpty())) {
            throw new IllegalArgumentException("REPAIR_SCOPE_INVALID");
        }
    }

    private boolean algorithmPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        return Objects.equals(task.getRepairType(), 6) && List.of(2).equals(scope.getSteps());
    }

    private List<JSONObject> specialSnapshots(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        InventoryRepairBatchReqDto request = new InventoryRepairBatchReqDto();
        request.setTenantId(task.getTenantId());
        request.setOrgId(task.getOrgId());
        request.setCursorId(task.getCursorId());
        // 6/1也可能需要完整复算已订正历史，使用阶段2只读证据集，实际执行步骤仍由原任务决定。
        request.setRepairType(6);
        request.setStep(2);
        request.setSkuPdIds(scope.getSkuPdIds());
        request.setBillIds(scope.getBillIds());
        request.setAllOrg(scope.getAllOrg());
        var result = wmsClient.queryCostRepairFacts(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new IllegalStateException("REPAIR_COST_FACT_QUERY_UNKNOWN");
        }
        MigrationCostRepairFactsRespDto facts = result.getData();
        if (facts.getGroups() == null || facts.getGroups().size() > 100 || facts.getOwnerships() == null
                || facts.getOutbounds() == null) {
            throw new IllegalStateException("REPAIR_COST_FACT_QUERY_INVALID");
        }
        List<Long> skus = facts.getGroups().stream().map(row -> new JSONObject(row).getLong("skuPdId")).distinct().toList();
        if (skus.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> layers = mapper.layers(task, skus);
        List<Map<String, Object>> pools = mapper.pools(task, skus);
        List<Map<String, Object>> settlements = mapper.settlements(task, skus);
        boolean completeScopeEvidence = algorithmPage(task, scope) || containsScopeCorrection(settlements);
        List<Map<String, Object>> frozenResults = settlements.isEmpty() ? List.of() : frozenResultService.query(task,
                settlements.stream().map(row -> new JSONObject(row).getLong("id")).toList());
        Map<Long, List<Integer>> frozenPositions = evidencePositions(frozenResults, "settlementId");
        // 每页来源只建立一次索引，避免每个组重复遍历整页及构造相同 JSON 对象。
        Map<String, List<Map<String, Object>>> ownershipIndex = indexed(facts.getOwnerships(), true);
        Map<String, List<Map<String, Object>>> outboundIndex = indexed(facts.getOutbounds(), false);
        Map<String, List<Map<String, Object>>> layerIndex = indexed(layers, false);
        Map<String, List<Map<String, Object>>> poolIndex = indexed(pools, false);
        Map<String, List<Map<String, Object>>> settlementIndex = indexed(settlements, false);
        List<Long> originMovements = Stream.concat(facts.getOwnerships().stream()
                        .map(row -> new JSONObject(row).getLong("receiptMovementDetailId")), layers.stream().map(JSONObject::new)
                        .map(row -> row.getLong("movementDetailId")))
                .filter(id -> id != null && id > 0).distinct().toList();
        List<Map<String, Object>> origins = origins(task, originMovements);
        List<Long> transferIbds = origins.stream().map(JSONObject::new)
                .filter(row -> Objects.equals(row.getInteger("inboundBillType"), 21))
                .map(row -> row.getLong("legacyIbdId")).filter(Objects::nonNull).distinct().toList();
        List<Map<String, Object>> transferPairs = transferIbds.isEmpty() ? List.of() : mapper.transferPairs(task, transferIbds);
        Map<String, List<Map<String, Object>>> transferIndex = indexed(transferPairs, true);
        Map<String, List<Map<String, Object>>> originIndex = indexed(origins, false);
        List<JSONObject> snapshots = new ArrayList<>();
        for (Map<String, Object> source : facts.getGroups()) {
            JSONObject snapshot = new JSONObject(source);
            snapshot.put("tenantId", task.getTenantId());
            snapshot.put("orgId", task.getOrgId());
            List<Map<String, Object>> skuOwnerships = ownershipIndex.getOrDefault(String.valueOf(snapshot.getLong("skuPdId")), List.of());
            // 缺仓别来源仍必须保留，不能因索引分组而隐藏原有来源异常。
            List<Map<String, Object>> ownerships = skuOwnerships.stream().filter(row -> row.get("warehouseType") == null
                    || Objects.equals(new JSONObject(row).getInteger("warehouseType"), snapshot.getInteger("warehouseType"))).toList();
            if (!completeScopeEvidence) {
                ownerships = ownerships.stream().map(row -> {
                    Map<String, Object> original = new LinkedHashMap<>(row);
                    original.remove("originalQuantity");
                    return original;
                }).toList();
            }
            snapshot.put("ownerships", ownerships);
            snapshot.put("ownershipSourceMissing", skuOwnerships.stream().anyMatch(row -> row.get("warehouseType") == null));
            snapshot.put("outbounds", selected(outboundIndex, snapshot));
            snapshot.put("layers", selected(layerIndex, snapshot));
            snapshot.put("pools", selected(poolIndex, snapshot));
            snapshot.put("settlements", selected(settlementIndex, snapshot));
            Set<Long> settlementIds = selected(settlementIndex, snapshot).stream()
                    .map(row -> new JSONObject(row).getLong("id")).collect(Collectors.toSet());
            snapshot.put("frozenResults", evidenceRows(frozenResults, frozenPositions, settlementIds));
            snapshot.put("origins", selected(originIndex, snapshot));
            snapshot.put("transferPairs", transferIndex.getOrDefault(String.valueOf(snapshot.getLong("skuPdId")), List.of()));
            List<JSONObject> owns = snapshot.getJSONArray("ownerships").toJavaList(JSONObject.class);
            snapshot.put("pdId", owns.isEmpty() ? 0L : owns.get(0).getLong("pdId"));
            snapshots.add(snapshot);
        }
        if (completeScopeEvidence) {
            attachScopeEvidence(task, skus, facts, snapshots);
            if (algorithmPage(task, scope)) {
                displayCostAuditService.attachSources(snapshots);
                return algorithmDelivery.restoreKnownReferences(task, snapshots.stream()
                        .map(snapshot -> JSON.parseObject(snapshot.toJSONString())).toList());
            }
        }
        return snapshots;
    }

    /**
     * 仅识别实际保存的版本2标记，真实性由完整Scope复算证明，不因有标记直接放行。
     */
    private boolean containsScopeCorrection(List<Map<String, Object>> settlements) {
        for (Map<String, Object> settlement : settlements) {
            String text = new JSONObject(settlement).getString("payload");
            if (JSON.isValidObject(text)) {
                JSONObject correction = JSON.parseObject(text).getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
                if (correction != null && Objects.equals(correction.getInteger("schemaVersion"), 2)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 完整批量装载范围证据，供6/2纠正及6/1验真已订正的完整账组。
     */
    private void attachScopeEvidence(InventoryRepairTask task, List<Long> skus, MigrationCostRepairFactsRespDto facts,
                                      List<JSONObject> snapshots) {
        Map<String, List<Map<String, Object>>> sources = indexed(mapper.historicalOutboundSources(task, skus), true);
        Map<String, List<Map<String, Object>>> deletedPools = indexed(mapper.deletedPools(task, skus), false);
        Map<Long, JSONObject> valuations = mapper.layerValuations(task, skus).stream().map(JSONObject::new)
                .collect(Collectors.toMap(row -> row.getLong("id"), Function.identity()));
        Map<String, List<Map<String, Object>>> references = facts.getCostReferences() == null ? Map.of()
                : indexed(facts.getCostReferences(), false);
        Map<String, List<Map<String, Object>>> changes = facts.getOwnershipChanges() == null ? Map.of()
                : indexed(facts.getOwnershipChanges(), false);
        List<Long> obdIds = snapshots.stream().flatMap(snapshot -> snapshot.getJSONArray("outbounds")
                        .toJavaList(JSONObject.class).stream())
                .filter(row -> "wms_inv_obd_record".equals(row.getString("sourceTable")))
                .map(row -> row.getLong("sourcePrimaryKey")).filter(Objects::nonNull).distinct().toList();
        Map<String, List<Map<String, Object>>> pending = obdIds.isEmpty() ? Map.of()
                : indexed(mapper.pendingTransfers(task, obdIds), true);
        Map<String, List<Map<String, Object>>> transits = facts.getTransferTransits() == null ? Map.of()
                : indexed(facts.getTransferTransits(), true);
        for (JSONObject snapshot : snapshots) {
            snapshot.put("historicalOutbounds", sources.getOrDefault(String.valueOf(snapshot.getLong("skuPdId")), List.of()));
            snapshot.put("deletedPools", selected(deletedPools, snapshot));
            List<JSONObject> valuedLayers = snapshot.getJSONArray("layers").toJavaList(JSONObject.class);
            for (JSONObject layer : valuedLayers) {
                JSONObject valuation = valuations.get(layer.getLong("id"));
                layer.put("unitCost", valuation == null ? null : valuation.get("unitCost"));
            }
            snapshot.put("layers", valuedLayers);
            snapshot.put("costReferences", facts.getCostReferences() == null ? null : selected(references, snapshot));
            snapshot.put("ownershipChanges", facts.getOwnershipChanges() == null ? null : selected(changes, snapshot));
            // 保留同SKU全部仓别及异常候选，不能先过滤冲突在途再证明唯一来源。
            String skuKey = String.valueOf(snapshot.getLong("skuPdId"));
            snapshot.put("pendingTransfers", pending.getOrDefault(skuKey, List.of()));
            snapshot.put("transferTransits", facts.getTransferTransits() == null ? null : transits.getOrDefault(skuKey, List.of()));
        }
    }

    /**
     * 同SKU仓别装载完整双方法、各代账、原切片来源和跨库实物链，不预先删去待诊断旧代。
     */
    private List<JSONObject> historicalSnapshots(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        List<Map<String, Object>> targets = mapper.evidencePage(task, scope);
        if (targets.isEmpty()) {
            return List.of();
        }
        // 1. 本地完整账组及全部直接逆向引用一次装载，重复来源交由Planner判定。
        List<Long> skus = targets.stream().map(row -> new JSONObject(row).getLong("skuPdId")).distinct().toList();
        List<Map<String, Object>> layers = mapper.layers(task, skus);
        List<Map<String, Object>> settlements = mapper.settlements(task, skus);
        List<Map<String, Object>> facts = mapper.frozenFacts(task, skus);
        List<Long> targetIds = targets.stream().map(row -> new JSONObject(row).getLong("id")).toList();
        // 按本页批次定位分片并完整转换；不复用跨页快照，不改变写前和验后读取。
        List<Map<String, Object>> frozenResults = mapper.indexedFrozenResults(task, targetIds);
        Map<Long, List<Integer>> frozenPositions = evidencePositions(frozenResults, "settlementId");
        Map<String, List<Map<String, Object>>> layerIndex = indexed(layers, false);
        Map<String, List<Map<String, Object>>> settlementIndex = indexed(settlements, false);
        Map<String, List<Map<String, Object>>> factIndex = indexed(facts, false);
        List<Map<String, Object>> consumers = new ArrayList<>(targets);
        // 同一目标的后继仅计算一次；保留原候选顺序和重复行，不改变各组快照内容。
        Map<Long, List<Map<String, Object>>> successorIndex = new LinkedHashMap<>();
        targets.forEach(target -> {
            JSONObject group = new JSONObject(target);
            List<Map<String, Object>> successors = successors(group, selected(settlementIndex, group));
            successorIndex.put(group.getLong("id"), successors);
            consumers.addAll(successors);
        });
        Map<String, Set<Long>> fifoSources = new LinkedHashMap<>();
        Set<Long> sourceIds = fifoSourceIds(consumers, fifoSources);
        List<Map<String, Object>> sourceSettlements = settlements.stream()
                .filter(row -> sourceIds.contains(new JSONObject(row).getLong("id"))).toList();
        List<Long> sourceMovements = movementIds(sourceSettlements);
        // 2. 原切片入库与所有候选出库按明确ID分批只读，缺失ID仍由WMS显式返回。
        Map<String, List<Map<String, Object>>> originIndex = indexed(origins(task, sourceMovements), false);
        List<Map<String, Object>> movementSettlements = new ArrayList<>(consumers);
        movementSettlements.addAll(sourceSettlements);
        List<Map<String, Object>> live = liveMovements(task, movementIds(movementSettlements));
        List<Long> referenceIds = historicalReferenceIds(targets, live, fifoSources);
        List<Map<String, Object>> references = referenceIds.isEmpty() ? List.of() : mapper.historicalReferences(task, referenceIds);
        Map<Long, List<Integer>> referencePositions = evidencePositions(references, "targetId");
        Map<Long, List<Integer>> livePositions = evidencePositions(live, "requestedMovementDetailId");
        return targets.stream().map(target -> {
            JSONObject group = new JSONObject(target);
            JSONObject snapshot = new JSONObject();
            snapshot.put("target", target);
            snapshot.put("frozenResults", evidenceRows(frozenResults, frozenPositions, Set.of(group.getLong("id"))));
            snapshot.put("origins", selected(originIndex, group));
            snapshot.put("facts", selected(factIndex, group));
            snapshot.put("layers", selected(layerIndex, group));
            snapshot.put("settlements", selected(settlementIndex, group));
            snapshot.put("successors", successorIndex.get(group.getLong("id")));
            Set<Long> groupReferences = new LinkedHashSet<>(fifoSourceIds(List.of(target), fifoSources));
            groupReferences.add(group.getLong("id"));
            snapshot.put("references", evidenceRows(references, referencePositions, groupReferences));
            Set<Long> relevant = new LinkedHashSet<>(movementIds(List.of(target)));
            relevant.addAll(sourceMovements);
            relevant.addAll(movementIds(successorIndex.get(group.getLong("id"))));
            snapshot.put("liveMovements", evidenceRows(live, livePositions, relevant));
            return snapshot;
        }).toList();
    }

    /**
     * 页内按证据身份索引原行位置；相同身份的多条证据全部保留。
     *
     * @param rows  原查询顺序的完整证据
     * @param field 身份字段
     * @return 身份到全部原位置的索引
     */
    private Map<Long, List<Integer>> evidencePositions(List<Map<String, Object>> rows, String field) {
        Map<Long, List<Integer>> positions = new LinkedHashMap<>();
        for (int position = 0; position < rows.size(); position++) {
            Long id = new JSONObject(rows.get(position)).getLong(field);
            positions.computeIfAbsent(id, ignored -> new ArrayList<>()).add(position);
        }
        return positions;
    }

    /**
     * 按原查询顺序提取命中行，与原流式过滤逐项一致，保持摘要及歧义判定不变。
     *
     * @param rows      原完整证据
     * @param positions 身份对应的全部原位置
     * @param ids       原过滤条件中的身份集合
     * @return 原对象及原顺序，保留重复行且不新增字段
     */
    private List<Map<String, Object>> evidenceRows(List<Map<String, Object>> rows,
                                                   Map<Long, List<Integer>> positions, Set<Long> ids) {
        BitSet selected = new BitSet(rows.size());
        for (Long id : ids) {
            for (Integer position : positions.getOrDefault(id, List.of())) {
                selected.set(position);
            }
        }
        return selected.stream().mapToObj(rows::get).toList();
    }

    /**
     * 只有批次桥接已不存在且实物流水缺失的旧代候选才核逆向引用，现行对象不扫描全组织JSON。
     */
    private List<Long> historicalReferenceIds(List<Map<String, Object>> targets, List<Map<String, Object>> live,
                                              Map<String, Set<Long>> fifoSources) {
        Set<Long> result = new LinkedHashSet<>();
        Map<Long, List<Integer>> positions = evidencePositions(live, "requestedMovementDetailId");
        for (Map<String, Object> value : targets) {
            JSONObject target = new JSONObject(value);
            Long batchId = target.getLong("sourceMigrationBatchId");
            if (batchId != null && batchId > 0) {
                continue;
            }
            List<Integer> movement = positions.getOrDefault(target.getLong("movementDetailId"), List.of());
            if (movement.size() == 1 && live.get(movement.get(0)).get("movementId") == null
                    && live.get(movement.get(0)).get("movementDetailId") == null) {
                result.add(target.getLong("id"));
                result.addAll(fifoSourceIds(List.of(value), fifoSources).stream().filter(id -> id > 0).toList());
            }
        }
        return new ArrayList<>(result);
    }

    /**
     * 只提供同一旧OBD、不同有效代的FIFO候选，是否完整替代由Planner按全链判定。
     */
    private List<Map<String, Object>> successors(JSONObject target, List<Map<String, Object>> settlements) {
        String source = sourceIdentity(target);
        if (source == null) {
            return List.of();
        }
        return settlements.stream().filter(value -> {
            JSONObject row = new JSONObject(value);
            return Objects.equals(row.getInteger("costMethod"), 1) && Objects.equals(row.getInteger("settlementType"), 1)
                    && Objects.equals(row.getInteger("status"), 2) && row.getLong("replayBatchId") != null
                    && !Objects.equals(row.getLong("replayBatchId"), target.getLong("replayBatchId"))
                    && source.equals(sourceIdentity(row));
        }).toList();
    }

    private String sourceIdentity(JSONObject settlement) {
        String key = settlement.getString("settlementOrderKey");
        String fact = settlement.getString("factKey");
        if (key == null || fact == null || !key.startsWith("wms_inv_obd_record:") || !key.endsWith(":" + fact)) {
            return null;
        }
        String identity = key.substring(0, key.length() - fact.length() - 1);
        return identity.matches("wms_inv_obd_record:[0-9]+") ? identity : null;
    }

    /**
     * 只提取真实保存的原入结转ID，不为非法或缺失切片补造默认来源。
     */
    private Set<Long> fifoSourceIds(List<Map<String, Object>> consumers, Map<String, Set<Long>> fifoSources) {
        Set<Long> result = new LinkedHashSet<>();
        for (Map<String, Object> value : consumers) {
            String text = new JSONObject(value).getString("payload");
            result.addAll(fifoSources.computeIfAbsent(text, this::parseFifoSourceIds));
        }
        return result;
    }

    /**
     * 仅复用本次取证内的只读来源ID；缓存不进入快照，写前复读及验后均重新解析。
     */
    private Set<Long> parseFifoSourceIds(String text) {
        Set<Long> result = new LinkedHashSet<>();
        if (!JSON.isValidObject(text)) {
            return result;
        }
        JSONObject payload = JSON.parseObject(text);
        JSONObject correction = payload.getJSONObject(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD);
        Object slices = correction != null && Objects.equals(correction.getInteger("schemaVersion"), 2)
                ? correction.get("consumptions") : payload.get("fifoLayers");
        if (!(slices instanceof JSONArray array)) {
            return result;
        }
        for (Object slice : array) {
            if (slice instanceof JSONObject row && row.getLong("layerSettlementId") != null) {
                result.add(row.getLong("layerSettlementId"));
            }
        }
        return result;
    }

    private List<Long> movementIds(List<Map<String, Object>> settlements) {
        return settlements.stream().map(JSONObject::new).map(row -> row.getLong("movementDetailId"))
                .filter(id -> id != null && id > 0).distinct().toList();
    }

    /**
     * 明确流水ID每500条跨服务只读，禁止截断事实或以请求失败当成流水不存在。
     */
    private List<Map<String, Object>> liveMovements(InventoryRepairTask task, List<Long> ids) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (int start = 0; start < ids.size(); start += 500) {
            InventoryRepairBatchReqDto request = new InventoryRepairBatchReqDto();
            request.setTenantId(task.getTenantId());
            request.setOrgId(task.getOrgId());
            request.setRepairType(7);
            List<Long> batch = ids.subList(start, Math.min(start + 500, ids.size()));
            request.setMovementDetailIds(batch);
            var response = wmsClient.queryCostMovementEvidence(request);
            if (response == null || !response.isSuccess() || response.getData() == null) {
                throw new IllegalStateException("REPAIR_COST_FACT_QUERY_UNKNOWN");
            }
            List<Map<String, Object>> rows = response.getData();
            if (rows.stream().anyMatch(row -> !batch.contains(new JSONObject(row).getLong("requestedMovementDetailId")))
                    || batch.stream().anyMatch(id -> rows.stream().noneMatch(row ->
                    Objects.equals(new JSONObject(row).getLong("requestedMovementDetailId"), id)))) {
                throw new IllegalStateException("REPAIR_COST_FACT_QUERY_INVALID");
            }
            result.addAll(rows);
        }
        return result;
    }

    /**
     * 原入库流水限定一次来源读取，原标记解析结果随快照进入预检摘要和提交前重读。
     */
    private List<Map<String, Object>> origins(InventoryRepairTask task, List<Long> movementDetailIds) {
        List<Map<String, Object>> result = new ArrayList<>();
        // 每批只读取明确原流水，不截断来源；全部映射候选交由解析服务核验。
        for (int start = 0; start < movementDetailIds.size(); start += 500) {
            result.addAll(originBatch(task, movementDetailIds.subList(start, Math.min(start + 500, movementDetailIds.size()))));
        }
        return result;
    }

    private List<Map<String, Object>> originBatch(InventoryRepairTask task, List<Long> movementDetailIds) {
        InventoryRepairBatchReqDto request = new InventoryRepairBatchReqDto();
        request.setTenantId(task.getTenantId());
        request.setOrgId(task.getOrgId());
        request.setReceiptMovementDetailIds(movementDetailIds);
        request.setRepairType(task.getRepairType());
        var response = wmsClient.ownershipOrigins(request);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new IllegalStateException("REPAIR_COST_ORIGIN_QUERY_UNKNOWN");
        }
        return ownershipSourceService.resolve(request, response.getData());
    }

    /**
     * 按查询原序建立页内事实索引，保留重复来源用于原有歧义校验。
     */
    private Map<String, List<Map<String, Object>>> indexed(List<Map<String, Object>> rows, boolean skuOnly) {
        Map<String, List<Map<String, Object>>> indexed = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            JSONObject value = new JSONObject(row);
            String key = String.valueOf(value.getLong("skuPdId"));
            if (!skuOnly) {
                key += ":" + value.getInteger("warehouseType");
            }
            indexed.computeIfAbsent(key, ignored -> new ArrayList<>()).add(row);
        }
        return indexed;
    }

    private List<Map<String, Object>> selected(Map<String, List<Map<String, Object>>> indexed, JSONObject group) {
        return indexed.getOrDefault(group.getLong("skuPdId") + ":" + group.getInteger("warehouseType"), List.of());
    }

    private MigrationCostRepairPlan plan(InventoryRepairTask task, InventoryRepairSubmitReqVo scope, JSONObject snapshot) {
        MigrationCostRepairPlan candidate = algorithmPage(task, scope) ? algorithmPlanner.plan(snapshot, task.getCreateBy())
                : task.getRepairType() == 6 ? specialPlanner.plan(snapshot, task.getCreateBy(), scope.getBillIds())
                : historicalPlanner.plan(snapshot, task.getCreateBy());
        if (algorithmPage(task, scope)) {
            displayCostAuditService.assess(snapshot, candidate);
        }
        protectOriginalAmounts(candidate);
        return candidate;
    }

    /**
     * 无金额差计划逐字段证明后走专用非金额SQL；金额纠正须另行通过真实来源证明路径。
     */
    private void protectOriginalAmounts(MigrationCostRepairPlan plan) {
        if (!hasFinancialWrites(plan) || MigrationCostAmountPreservingPolicy.permits(plan)
                || MigrationCostProvenAmountPolicy.permits(plan)) {
            return;
        }
        boolean amountChanged = Stream.of(plan.getSettlementUpdates(), plan.getLayerUpdates(), plan.getPoolUpdates())
                .flatMap(List::stream).anyMatch(row -> amountDiffers(row, "oldAmount", "newAmount"))
                || plan.getSettlementUpdates().stream().anyMatch(row -> amountDiffers(row, "costVarianceAmount", "newVariance"))
                || Stream.concat(plan.getLayerInserts().stream(), plan.getPoolInserts().stream())
                .anyMatch(row -> new JSONObject(row).getBigDecimal("amount") != null
                        && new JSONObject(row).getBigDecimal("amount").signum() != 0);
        String reason = amountChanged ? "COST_ORIGINAL_AMOUNT_CHANGE_PROTECTED" : "COST_AMOUNT_WRITE_REQUIRES_SEPARATION";
        Map<String, Integer> counts = Map.of("settlements", plan.getSettlementUpdates().size(),
                "layerUpdates", plan.getLayerUpdates().size(), "layerInserts", plan.getLayerInserts().size(),
                "poolUpdates", plan.getPoolUpdates().size(), "poolInserts", plan.getPoolInserts().size());
        // 保留原诊断、原计划原因及前像摘要；相等金额的范围写入不能误称真实金额差。
        plan.issue(reason, plan.getResult().getTargetId(), "protectedFinancialWritePlan", plan.getResult().getReasonCode(), counts,
                amountChanged ? "计划会变更金额或价差，须另行证明唯一正确值及差异原因，当前整组不写入"
                        : "财务写入可能重算单价或携带范围订正，须先证明并拆分为不改金额的专用写入");
        plan.getResult().setStatus(3);
        plan.getResult().setReasonCode(reason);
        plan.getResult().setUpdatedRows(0);
        clearWrites(plan);
        plan.getResult().setAfterPayload(plan.getResult().getBeforePayload());
        plan.attachIssues();
    }

    /**
     * 采用写集白名单；既有层池SQL会隐式计算单价，金额相等也不直接放行。
     */
    private boolean hasFinancialWrites(MigrationCostRepairPlan plan) {
        return !plan.getSettlementUpdates().isEmpty() || !plan.getLayerUpdates().isEmpty() || !plan.getLayerInserts().isEmpty()
                || !plan.getPoolUpdates().isEmpty() || !plan.getPoolInserts().isEmpty() || !plan.getTransitIdentityUpdates().isEmpty();
    }

    private boolean amountDiffers(Map<String, Object> row, String oldField, String newField) {
        JSONObject value = new JSONObject(row);
        if (!value.containsKey(oldField) || !value.containsKey(newField)) {
            // 缺字段仅能证明尚未拆分，不能诊断为已经证明金额变化；明确存在的NULL仍参与比较。
            return false;
        }
        if (value.get(oldField) == null || value.get(newField) == null) {
            return value.get(oldField) != value.get(newField);
        }
        return value.getBigDecimal(oldField).compareTo(value.getBigDecimal(newField)) != 0;
    }

    private void checkPrecheck(InventoryRepairTask task, List<MigrationCostRepairPlan> plans) {
        List<Long> targets = plans.stream().map(row -> row.getResult().getTargetId()).toList();
        if (targets.isEmpty()) {
            return;
        }
        List<InventoryRepairItem> prior = itemMapper.selectList(new LambdaQueryWrapper<InventoryRepairItem>()
                // 成本预检只比较身份、状态和完整证据摘要，不重复装载前后值快照。
                .select(InventoryRepairItem::getTargetId, InventoryRepairItem::getStatus, InventoryRepairItem::getEvidenceDigest)
                .eq(InventoryRepairItem::getTaskId, task.getPrecheckTaskId()).eq(InventoryRepairItem::getTenantId, task.getTenantId())
                .eq(InventoryRepairItem::getOrgId, task.getOrgId())
                .eq(InventoryRepairItem::getStep, JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class).getSteps().get(0))
                .eq(InventoryRepairItem::getDeleteFlag, 0).in(InventoryRepairItem::getTargetId, targets));
        Map<Long, InventoryRepairItem> byId = prior.stream().collect(Collectors.toMap(InventoryRepairItem::getTargetId,
                Function.identity()));
        for (MigrationCostRepairPlan candidate : plans) {
            InventoryRepairItemRespDto current = candidate.getResult();
            InventoryRepairItem previous = byId.get(current.getTargetId());
            if (current.getStatus() == 6 && (previous == null || !List.of(2, 6).contains(previous.getStatus())
                    || !Objects.equals(previous.getEvidenceDigest(), current.getEvidenceDigest()))) {
                block(candidate, "REPAIR_PRECHECK_EVIDENCE_CHANGED");
            }
        }
    }

    /**
     * 同页共享层只允许完全相同的来源计划；冲突对象保持阻塞，不任择一个来源落库。
     */
    private void reconcileSourceUpdates(List<MigrationCostRepairPlan> plans) {
        Map<Long, Map<String, Object>> byId = new LinkedHashMap<>();
        Set<Long> conflicts = new LinkedHashSet<>();
        for (MigrationCostRepairPlan plan : plans) {
            for (Map<String, Object> update : plan.getLayerSourceUpdates()) {
                Long id = new JSONObject(update).getLong("id");
                Map<String, Object> prior = byId.putIfAbsent(id, update);
                if (id == null || prior != null && !digestService.digest(prior).equals(digestService.digest(update))) {
                    conflicts.add(id);
                }
            }
        }
        for (MigrationCostRepairPlan plan : plans) {
            if (plan.getLayerSourceUpdates().stream().anyMatch(row -> conflicts.contains(new JSONObject(row).getLong("id")))) {
                block(plan, "REPAIR_COST_SOURCE_PLAN_CONFLICT");
            }
        }
    }

    private List<MigrationCostRepairPlan> changes(List<MigrationCostRepairPlan> plans) {
        return plans.stream().filter(row -> row.getResult().getStatus() == 6).toList();
    }

    /**
     * 只从已经通过预检的对象汇总，物理来源层按ID去重后执行一次CAS。
     */
    private Map<Long, Map<String, Object>> sourceUpdates(List<MigrationCostRepairPlan> plans) {
        Map<Long, Map<String, Object>> rows = new LinkedHashMap<>();
        for (MigrationCostRepairPlan plan : changes(plans)) {
            for (Map<String, Object> update : plan.getLayerSourceUpdates()) {
                rows.putIfAbsent(new JSONObject(update).getLong("id"), update);
            }
        }
        return rows;
    }

    /**
     * 单条CAS批量SQL的行数上限。整页直接拼接UNION ALL时，单页行数过大（如组织级5千+行）会撑爆
     * MySQL线程栈（error 1436 Thread stack overrun），此处按块切分保证每条SQL解析规模可控。
     */
    private static final int CAS_BATCH_SIZE = 200;

    private <T> List<List<T>> partition(List<T> rows, int size) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < rows.size(); i += size) {
            chunks.add(rows.subList(i, Math.min(i + size, rows.size())));
        }
        return chunks;
    }

    private void apply(InventoryRepairTask task, List<MigrationCostRepairPlan> plans) {
        List<MigrationCostRepairPlan> changes = changes(plans);
        if (changes.stream().anyMatch(plan -> hasFinancialWrites(plan) && !MigrationCostAmountPreservingPolicy.permits(plan)
                && !MigrationCostProvenAmountPolicy.permits(plan))) {
            throw new IllegalStateException("REPAIR_COST_AMOUNT_PROTECTION_VIOLATION");
        }
        // 确证金额路径独立CAS；保金额计划继续使用不含金额SET的原SQL。
        List<MigrationCostRepairPlan> proven = changes.stream().filter(plan -> hasFinancialWrites(plan)
                && !MigrationCostAmountPreservingPolicy.permits(plan)).toList();
        applyProvenAmounts(task, proven);
        changes = changes.stream().filter(plan -> !proven.contains(plan)).toList();
        List<Map<String, Object>> layerInserts = changes.stream().flatMap(row -> row.getLayerInserts().stream()).toList();
        List<Map<String, Object>> poolInserts = changes.stream().flatMap(row -> row.getPoolInserts().stream()).toList();
        List<Map<String, Object>> layerUpdates = changes.stream().flatMap(row -> row.getLayerUpdates().stream()).toList();
        List<Map<String, Object>> poolUpdates = changes.stream().flatMap(row -> row.getPoolUpdates().stream()).toList();
        List<Map<String, Object>> evidenceUpdates = changes.stream().flatMap(row -> row.getEvidenceUpdates().stream()).toList();
        List<Map<String, Object>> sources = new ArrayList<>(sourceUpdates(plans).values());
        List<Map<String, Object>> amounts = changes.stream().flatMap(row -> row.getSettlementUpdates().stream()).toList();
        // 复制来源元数据必须先于源版本CAS；重启遗留页可能已完成同一批写入，少命中改由后验目标态判定。
        // 批量CAS按块切分执行，避免单页超大SQL触发MySQL线程栈溢出(error 1436)。
        boolean applied = true;
        for (List<Map<String, Object>> chunk : partition(layerInserts, CAS_BATCH_SIZE)) {
            if (mapper.insertLayers(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(poolInserts, CAS_BATCH_SIZE)) {
            if (mapper.insertEmptyPools(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(layerUpdates, CAS_BATCH_SIZE)) {
            if (mapper.updateLayerScopes(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(poolUpdates, CAS_BATCH_SIZE)) {
            if (mapper.updatePoolQuantities(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(evidenceUpdates, CAS_BATCH_SIZE)) {
            if (mapper.updateEvidence(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(sources, CAS_BATCH_SIZE)) {
            if (mapper.updateLayerSources(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(amounts, CAS_BATCH_SIZE)) {
            if (mapper.updateSettlementScopes(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        if (!applied) {
            log.warn("成本补修CAS少命中，改由后验目标态判定是否已应用，task={}，cursor={}", task.getId(), task.getCursorId());
        }
    }

    /**
     * 完整组金融纠正专用入口；原像、原价差和原业务金额均由CAS绑定，少命中由后验目标态判定。
     */
    private void applyProvenAmounts(InventoryRepairTask task, List<MigrationCostRepairPlan> plans) {
        List<Map<String, Object>> settlements = plans.stream().flatMap(plan -> MigrationCostProvenAmountPolicy
                .bind(plan, plan.getSettlementUpdates(), "settlements", false).stream()).toList();
        List<Map<String, Object>> layers = plans.stream().flatMap(plan -> MigrationCostProvenAmountPolicy
                .bind(plan, plan.getLayerUpdates(), "layers", false).stream()).toList();
        List<Map<String, Object>> pools = plans.stream().flatMap(plan -> MigrationCostProvenAmountPolicy
                .bind(plan, plan.getPoolUpdates(), "pools", false).stream()).toList();
        List<Map<String, Object>> inserts = plans.stream().flatMap(plan -> MigrationCostProvenAmountPolicy
                .bind(plan, plan.getPoolInserts(), "pools", true).stream()).toList();
        // 重启遗留页可能已完成同一批确证写入，少命中改由后验目标态判定，避免无限重试。
        // 批量CAS按块切分执行，避免单页超大SQL触发MySQL线程栈溢出(error 1436)。
        boolean applied = true;
        for (List<Map<String, Object>> chunk : partition(inserts, CAS_BATCH_SIZE)) {
            if (mapper.insertProvenPools(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(layers, CAS_BATCH_SIZE)) {
            if (mapper.updateProvenLayers(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(pools, CAS_BATCH_SIZE)) {
            if (mapper.updateProvenPools(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        for (List<Map<String, Object>> chunk : partition(settlements, CAS_BATCH_SIZE)) {
            if (mapper.updateProvenAmounts(task, chunk) != chunk.size()) {
                applied = false;
            }
        }
        if (!applied) {
            log.warn("确证金额CAS少命中，改由后验目标态判定是否已应用，task={}，cursor={}", task.getId(), task.getCursorId());
        }
    }

    private void verify(InventoryRepairTask task, InventoryRepairSubmitReqVo scope, List<MigrationCostRepairPlan> plans,
                        List<JSONObject> before) {
        if (changes(plans).isEmpty()) {
            return;
        }
        // 1. 验后重新读取两库；类型7全页只允许本页精确声明的层引用或消费证据载荷变化。
        List<JSONObject> after = task.getRepairType() == 6 ? specialSnapshots(task, scope) : historicalSnapshots(task, scope);
        if (algorithmPage(task, scope)) {
            verifyAlgorithmPage(plans, before, after);
        }
        if (task.getRepairType() == 7) {
            verifyHistoricalPage(plans, before, after);
        }
        Map<Long, JSONObject> byId = after.stream().collect(Collectors.toMap(row -> task.getRepairType() == 6
                ? row.getLong("targetId") : row.getJSONObject("target").getLong("id"), Function.identity()));
        Set<Long> countedSources = new LinkedHashSet<>();
        // 2. source-only只证明引用完成，消费未通过仍阻塞；同页物理写入行数仅归账一次。
        for (MigrationCostRepairPlan changed : plans) {
            JSONObject snapshot = byId.get(changed.getResult().getTargetId());
            if (snapshot == null) {
                throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
            }
            if (changed.getResult().getStatus() != 6) {
                if (task.getRepairType() == 7) {
                    changed.getResult().setAfterPayload(digestService.canonicalize(snapshot));
                    changed.attachIssues();
                }
                continue;
            }
            MigrationCostRepairPlan checked = plan(task, scope, snapshot);
            if (!changed.getLayerSourceUpdates().isEmpty()) {
                verifySourceOnly(changed, checked, snapshot, countedSources);
                continue;
            }
            if (checked.getResult().getStatus() != 2) {
                throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
            }
            if (task.getRepairType() == 6 && !algorithmPage(task, scope)) {
                // 保存实际拆转计划及逐实收物理需求，供在线成本读取绑定真实来源，不能被验后快照覆盖。
                snapshot.put("scopeTransferPlan", JSON.parseObject(changed.getResult().getAfterPayload()));
            }
            changed.getResult().setAfterPayload(digestService.canonicalize(snapshot));
            changed.attachIssues();
            changed.getResult().setStatus(1);
            changed.getResult().setReasonCode("REPAIRED_AND_VERIFIED");
            changed.getResult().setUpdatedRows(changed.getLayerInserts().size() + changed.getLayerUpdates().size()
                    + changed.getPoolInserts().size() + changed.getPoolUpdates().size()
                    + changed.getEvidenceUpdates().size() + changed.getSettlementUpdates().size()
                    + changed.getTransitIdentityUpdates().size() * 2);
        }
    }

    /**
     * 保留原消费阻塞与验后新诊断；不得把来源补齐标为消费历史已修好。
     */
    private void verifySourceOnly(MigrationCostRepairPlan changed, MigrationCostRepairPlan checked, JSONObject snapshot,
                                  Set<Long> countedSources) {
        List<String> remaining = List.of("HISTORICAL_LAYER_BEFORE_AFTER_EVIDENCE_MISSING",
                "HISTORICAL_FIFO_QUANTITY_AMOUNT_MISMATCH", "HISTORICAL_FIFO_EVIDENCE_MISSING_OR_INCORRECT");
        if (!Objects.equals(changed.getResult().getReasonCode(), "HISTORICAL_LAYER_SOURCE_REPAIRABLE_EVIDENCE_PENDING")
                || checked.getIssues().stream().anyMatch(issue -> !remaining.contains(issue.getString("code")))
                || !List.of("ALREADY_CORRECT", "HISTORICAL_LAYER_BEFORE_AFTER_EVIDENCE_MISSING",
                        "HISTORICAL_FIFO_QUANTITY_AMOUNT_MISMATCH", "HISTORICAL_FIFO_EVIDENCE_MISSING_OR_INCORRECT")
                .contains(checked.getResult().getReasonCode())
                || !checked.getLayerSourceUpdates().isEmpty() || !changed.getEvidenceUpdates().isEmpty()
                || !changed.getLayerUpdates().isEmpty() || !changed.getPoolUpdates().isEmpty()
                || !changed.getLayerInserts().isEmpty() || !changed.getPoolInserts().isEmpty()
                || !changed.getTransitIdentityUpdates().isEmpty()) {
            throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
        }
        int updated = 0;
        for (Map<String, Object> source : changed.getLayerSourceUpdates()) {
            if (countedSources.add(new JSONObject(source).getLong("id"))) {
                updated++;
            }
        }
        for (JSONObject issue : checked.getIssues()) {
            if (!changed.getIssues().contains(issue)) {
                changed.getIssues().add(issue);
            }
        }
        JSONObject result = JSON.parseObject(digestService.canonicalize(snapshot));
        result.put("sourceReferenceVerified", true);
        changed.getResult().setAfterPayload(digestService.canonicalize(result));
        changed.getResult().setStatus(3);
        changed.getResult().setReasonCode("HISTORICAL_COST_FOLLOWUP_REQUIRED");
        changed.getResult().setUpdatedRows(updated);
        changed.attachIssues();
    }

    /**
     * 精确比较全页全部证据，所有共享层只替换明确的两个来源引用和版本，其他列均保持原值。
     */
    private void verifyHistoricalPage(List<MigrationCostRepairPlan> plans, List<JSONObject> before, List<JSONObject> after) {
        Map<Long, Map<String, Object>> sources = sourceUpdates(plans);
        Set<Long> observed = before.stream().flatMap(row -> row.getJSONArray("layers").toJavaList(JSONObject.class).stream())
                .map(row -> row.getLong("id")).collect(Collectors.toSet());
        if (!observed.containsAll(sources.keySet())) {
            throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
        }
        Map<Long, Map<String, Object>> payloads = new LinkedHashMap<>();
        for (MigrationCostRepairPlan changed : changes(plans)) {
            for (Map<String, Object> update : changed.getEvidenceUpdates()) {
                Long id = new JSONObject(update).getLong("id");
                if (payloads.putIfAbsent(id, update) != null) {
                    throw new IllegalStateException("REPAIR_COST_SOURCE_PLAN_CONFLICT");
                }
            }
        }
        List<JSONObject> expected = before.stream().map(row -> expectedHistoricalSnapshot(row, sources, payloads)).toList();
        List<JSONObject> actual = after.stream().map(row -> normalizedHistoricalSnapshot(row, payloads)).toList();
        if (!digestService.digest(expected).equals(digestService.digest(actual))) {
            throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
        }
    }

    private JSONObject expectedHistoricalSnapshot(JSONObject before, Map<Long, Map<String, Object>> sources,
                                                  Map<Long, Map<String, Object>> payloads) {
        JSONObject expected = JSON.parseObject(JSON.toJSONString(before));
        for (Object value : expected.getJSONArray("layers")) {
            JSONObject layer = (JSONObject) value;
            Map<String, Object> source = sources.get(layer.getLong("id"));
            if (source != null) {
                JSONObject update = new JSONObject(source);
                if (!Objects.equals(layer.getLong("version"), update.getLong("oldVersion"))
                        || !Objects.equals(layer.getLong("movementId"), 0L)
                        || !Objects.equals(layer.getLong("movementDetailId"), 0L)) {
                    throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
                }
                layer.put("movementId", update.getLong("movementId"));
                layer.put("movementDetailId", update.getLong("movementDetailId"));
                layer.put("version", update.getLong("oldVersion") + 1);
            }
        }
        replaceExpectedPayload(expected.getJSONObject("target"), payloads);
        for (String field : List.of("settlements", "successors")) {
            expected.getJSONArray(field).forEach(row -> replaceExpectedPayload((JSONObject) row, payloads));
        }
        return normalizedHistoricalSnapshot(expected, payloads);
    }

    private void replaceExpectedPayload(JSONObject row, Map<Long, Map<String, Object>> payloads) {
        Map<String, Object> update = payloads.get(row.getLong("id"));
        if (update != null) {
            row.put("payload", update.get("newPayload"));
        }
    }

    /**
     * 仅对计划修改的JSON载荷按语义归一，仍保留并比较所有字段，不删除任何证据或版本。
     */
    private JSONObject normalizedHistoricalSnapshot(JSONObject source, Map<Long, Map<String, Object>> payloads) {
        JSONObject result = JSON.parseObject(JSON.toJSONString(source));
        normalizeChangedPayload(result.getJSONObject("target"), payloads);
        for (String field : List.of("settlements", "successors")) {
            result.getJSONArray(field).forEach(row -> normalizeChangedPayload((JSONObject) row, payloads));
        }
        return result;
    }

    private void normalizeChangedPayload(JSONObject row, Map<Long, Map<String, Object>> payloads) {
        if (payloads.containsKey(row.getLong("id"))) {
            Object payload = row.get("payload");
            if (payload instanceof String value) {
                if (!JSON.isValidObject(value)) {
                    throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
                }
                row.put("payload", JSON.parseObject(value));
            } else if (!(payload instanceof JSONObject)) {
                throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
            }
        }
    }

    /**
     * 算法纠正只允许计划中声明的系统金额、价差、载荷、池金额及乐观版本变化。
     */
    private void verifyAlgorithmPage(List<MigrationCostRepairPlan> plans, List<JSONObject> before, List<JSONObject> after) {
        Map<Long, JSONObject> amounts = new LinkedHashMap<>();
        Map<Long, JSONObject> pools = new LinkedHashMap<>();
        Map<Long, JSONObject> layers = new LinkedHashMap<>();
        List<Map<String, Object>> transitUpdates = new ArrayList<>();
        Map<Long, MigrationCostRepairPlan> groups = new LinkedHashMap<>();
        for (MigrationCostRepairPlan plan : changes(plans)) {
            plan.getSettlementUpdates().forEach(row -> amounts.put(new JSONObject(row).getLong("id"), new JSONObject(row)));
            plan.getPoolUpdates().forEach(row -> {
                JSONObject update = new JSONObject(row);
                update.put("provenAmountWrite", !MigrationCostAmountPreservingPolicy.permits(plan));
                pools.put(update.getLong("id"), update);
            });
            plan.getLayerUpdates().forEach(row -> layers.put(new JSONObject(row).getLong("id"), new JSONObject(row)));
            transitUpdates.addAll(plan.getTransitIdentityUpdates());
            groups.put(plan.getResult().getTargetId(), plan);
        }
        List<JSONObject> expected = JSON.parseArray(JSON.toJSONString(before)).toJavaList(JSONObject.class);
        List<JSONObject> actual = JSON.parseArray(JSON.toJSONString(after)).toJavaList(JSONObject.class);
        // 1. 完整快照只替换计划明确声明的量额、范围、证明及版本。
        for (JSONObject snapshot : expected) {
            // 同SKU全部仓别都保留在途反证，纠正后的双版本必须在每份完整快照中同步验真。
            Set<Long> transitIds = snapshot.getJSONArray("transferTransits") == null ? Set.of()
                    : snapshot.getJSONArray("transferTransits").toJavaList(JSONObject.class).stream()
                    .map(row -> row.getLong("transitId")).collect(Collectors.toSet());
            List<Map<String, Object>> relevantTransits = transitUpdates.stream()
                    .filter(row -> transitIds.contains(new JSONObject(row).getLong("transitId"))).toList();
            if (!relevantTransits.isEmpty()) {
                replaceExpectedTransits(snapshot, relevantTransits);
            }
            for (JSONObject row : snapshot.getJSONArray("settlements").toJavaList(JSONObject.class)) {
                JSONObject update = amounts.get(row.getLong("id"));
                if (update != null) {
                    row.put("amount", update.get("newAmount"));
                    row.put("costVarianceAmount", update.get("newVariance"));
                    row.put("payload", update.get("newPayload"));
                    row.put("version", update.getLong("oldVersion") + 1);
                    replaceScope(row, update);
                }
            }
            replaceAlgorithmBalances(snapshot, "layers", layers);
            replaceAlgorithmBalances(snapshot, "pools", pools);
            MigrationCostRepairPlan plan = groups.get(snapshot.getLong("targetId"));
            if (plan != null) {
                appendExpectedPools(snapshot, plan);
            }
            if (snapshot.getJSONArray("costReferences") != null) {
                for (JSONObject reference : snapshot.getJSONArray("costReferences").toJavaList(JSONObject.class)) {
                    JSONObject update = amounts.get(reference.getLong("settlementId"));
                    if (update != null && (update.getBigDecimal("oldAmount").compareTo(update.getBigDecimal("newAmount")) != 0
                            || !Objects.equals(reference.getLong("referenceTenantId"), snapshot.getLong("tenantId"))
                            || !Objects.equals(reference.getLong("referenceOrgId"), snapshot.getLong("orgId")))) {
                        reference.put("amount", update.get("newAmount"));
                        if (update.getBigDecimal("oldAmount").compareTo(update.getBigDecimal("newAmount")) != 0) {
                            reference.put("unitCost", MigrationCostProvenAmountPolicy.unitCost(
                                    update.getBigDecimal("newAmount"), update.getBigDecimal("quantity")));
                        }
                        // WMS的Long按字符串返回；预期像沿原引用字段类型构造，避免把正确范围误判为摘要变化。
                        reference.put("referenceTenantId", reference.get("referenceTenantId") instanceof String
                                ? snapshot.getString("tenantId") : snapshot.get("tenantId"));
                        reference.put("referenceOrgId", reference.get("referenceOrgId") instanceof String
                                ? snapshot.getString("orgId") : snapshot.get("orgId"));
                    }
                }
            }
        }
        // 2. JSON语义归一后比较全部证据；新增池只按真实主键排序，不隐藏任何其他变化。
        for (JSONObject snapshot : Stream.concat(expected.stream(), actual.stream()).toList()) {
            for (JSONObject row : snapshot.getJSONArray("settlements").toJavaList(JSONObject.class)) {
                if (amounts.containsKey(row.getLong("id"))) {
                    row.put("payload", JSON.parseObject(row.getString("payload")));
                }
            }
            List<JSONObject> sorted = snapshot.getJSONArray("pools").toJavaList(JSONObject.class).stream()
                    .sorted(Comparator.comparing(row -> row.getLong("id"))).toList();
            snapshot.put("pools", sorted);
        }
        if (!digestService.digest(expected).equals(digestService.digest(actual))) {
            throw new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED");
        }
    }

    /**
     * 在途双版本仅按已证写集推进，预期像保留原HTTP字段类型，完整实际像仍严格比较。
     */
    private void replaceExpectedTransits(JSONObject snapshot, List<Map<String, Object>> updates) {
        List<JSONObject> originals = snapshot.getJSONArray("transferTransits").toJavaList(JSONObject.class);
        JSONObject corrected = MigrationTransitIdentityRepairPlanner.correctedView(snapshot, updates, true);
        List<JSONObject> transits = corrected.getJSONArray("transferTransits").toJavaList(JSONObject.class);
        // correctedView只深拷贝并原位纠正，沿原顺序保留每条证据及重复行。
        for (int index = 0; index < transits.size(); index++) {
            JSONObject transit = transits.get(index);
            JSONObject original = originals.get(index);
            for (String field : List.of("version", "movementDetailVersion")) {
                if (original.get(field) instanceof String) {
                    transit.put(field, transit.getString(field));
                }
            }
        }
        snapshot.put("transferTransits", corrected.get("transferTransits"));
    }

    private void replaceAlgorithmBalances(JSONObject snapshot, String field, Map<Long, JSONObject> updates) {
        for (JSONObject row : snapshot.getJSONArray(field).toJavaList(JSONObject.class)) {
            JSONObject update = updates.get(row.getLong("id"));
            if (update != null) {
                row.put("quantity", update.get("newQuantity"));
                row.put("amount", update.get("newAmount"));
                row.put("version", update.getLong("oldVersion") + 1);
                if (field.equals("layers")) {
                    row.put("status", update.getBigDecimal("newQuantity").signum() == 0 ? 1 : 0);
                } else if (row.containsKey("averageUnitCost") && update.getBooleanValue("provenAmountWrite")) {
                    row.put("averageUnitCost", MigrationCostProvenAmountPolicy.unitCost(
                            update.getBigDecimal("newAmount"), update.getBigDecimal("newQuantity")));
                }
                replaceScope(row, update);
            }
        }
    }

    private void replaceScope(JSONObject row, JSONObject update) {
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
            String name = "new" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            if (update.get(name) != null) {
                row.put(field, update.get(name));
            }
        }
    }

    private void appendExpectedPools(JSONObject snapshot, MigrationCostRepairPlan plan) {
        for (Map<String, Object> value : plan.getPoolInserts()) {
            JSONObject insert = new JSONObject(value);
            JSONObject template = snapshot.getJSONArray("pools").toJavaList(JSONObject.class).stream()
                    .filter(row -> Objects.equals(row.getLong("id"), insert.getLong("sourceId"))).findFirst()
                    .orElseThrow(() -> new IllegalStateException("REPAIR_COST_POSTCHECK_FAILED"));
            JSONObject pool = new JSONObject(template);
            pool.put("id", insert.get("newId"));
            pool.put("costScopeType", 1);
            for (String field : List.of("orderType", "orderId", "orderLineId", "quantity", "amount")) {
                pool.put(field, insert.get(field));
            }
            pool.put("version", 0);
            if (pool.containsKey("averageUnitCost")) {
                pool.put("averageUnitCost", MigrationCostProvenAmountPolicy.unitCost(
                        insert.getBigDecimal("amount"), insert.getBigDecimal("quantity")));
            }
            snapshot.getJSONArray("pools").add(pool);
        }
    }

    private void block(MigrationCostRepairPlan plan, String reason) {
        plan.getResult().setStatus(3);
        plan.getResult().setReasonCode(reason);
        plan.issue(reason, plan.getResult().getTargetId(), "evidenceDigest", plan.getResult().getEvidenceDigest(), null,
                "重新只读预检当前来源，禁止使用旧计划覆盖变化");
        clearWrites(plan);
        plan.getResult().setAfterPayload(plan.getResult().getBeforePayload());
        plan.attachIssues();
    }

    /**
     * 阻塞对象清空全部八类写集，避免配套在途、来源补齐或证据更新残留成为部分执行。
     */
    private void clearWrites(MigrationCostRepairPlan plan) {
        plan.getLayerUpdates().clear();
        plan.getLayerInserts().clear();
        plan.getPoolUpdates().clear();
        plan.getPoolInserts().clear();
        plan.getEvidenceUpdates().clear();
        plan.getSettlementUpdates().clear();
        plan.getLayerSourceUpdates().clear();
        plan.getTransitIdentityUpdates().clear();
    }
}
