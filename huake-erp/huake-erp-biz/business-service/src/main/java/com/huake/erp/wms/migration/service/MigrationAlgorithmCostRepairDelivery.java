package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.api.dto.migration.AlgorithmCostRepairReqDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.MigrationCostValuationIntentMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 算法成本独立稳定意图及WMS引用回执；不能复用原迁移封存结果作为改价请求。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationAlgorithmCostRepairDelivery {
    private final MigrationCostValuationIntentService intentService;
    private final MigrationCostValuationIntentMapper mapper;
    private final MigrationWmsClient client;
    private final MigrationDigestService digestService;

    /**
     * 旧CVAL意图必须另行核对；CSCOPE和CPROVEN只能沿各自原命令归集，禁止换协议重解释。
     *
     * @param task 原算法执行页
     * @throws IllegalStateException 原页存在旧改价命令或新命令身份不符
     */
    public void requireAmountPreservingIntent(InventoryRepairTask task) {
        if (mapper.intent(key(task, "CVAL:")) != null) {
            log.warn("原金额保护拒绝自动归集已有算法意图 task={} cursor={}", task.getId(), task.getCursorId());
            throw new IllegalStateException("REPAIR_COST_AMOUNT_PROTECTION_EXISTING_INTENT");
        }
        originalRequest(task);
    }

    /**
     * 必须在任何ERP业务CAS之前完成；原意图已存在时完整原事实和请求均不得变化。
     *
     * @param task 原执行任务
     * @param snapshots 完整原事实
     * @param plans 通过预检的整组计划
     * @param receiptOnly 停止后的归集仅允许读取已提交回执
     * @return 待随ERP审计确认的原请求；无需远程引用订正时返回null
     */
    public AlgorithmCostRepairReqDto deliver(InventoryRepairTask task, List<JSONObject> snapshots,
                                              List<MigrationCostRepairPlan> plans, boolean receiptOnly) {
        log.info("开始核对算法成本原意图 task={} cursor={}", task.getId(), task.getCursorId());
        // 1. 整页身份、原事实和行序固定，同号不接受变化后的新计划。
        boolean financial = plans.stream().anyMatch(plan -> Objects.equals(plan.getResult().getStatus(), 6)
                && !MigrationCostAmountPreservingPolicy.permits(plan) && MigrationCostProvenAmountPolicy.permits(plan));
        AlgorithmCostRepairReqDto original = originalRequest(task);
        String prefix = original != null ? original.getOperationId().split(":")[0] + ":" : financial ? "CPROVEN:" : "CSCOPE:";
        if (financial && prefix.equals("CSCOPE:")) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        AlgorithmCostRepairReqDto request = key(task, prefix);
        request.setOperatorId(task.getCreateBy());
        request.setInputDigest(digestService.digest(snapshots));
        List<Map<String, Object>> changes = new ArrayList<>();
        List<Map<String, Object>> transitUpdates = new ArrayList<>();
        for (MigrationCostRepairPlan plan : plans) {
            if (!Objects.equals(plan.getResult().getStatus(), 6)) {
                continue;
            }
            if (!MigrationCostAmountPreservingPolicy.permits(plan)
                    && !MigrationCostProvenAmountPolicy.permits(plan)) {
                throw new IllegalStateException("REPAIR_COST_AMOUNT_PROTECTION_VIOLATION");
            }
            plan.getTransitIdentityUpdates().forEach(row -> transitUpdates.add(new LinkedHashMap<>(row)));
            for (Map<String, Object> value : plan.getSettlementUpdates()) {
                JSONObject row = new JSONObject(value);
                if (row.getLong("outboundId") != null && row.getLong("outboundId") > 0) {
                    JSONObject change = new JSONObject();
                    for (String field : List.of("id", "outboundId", "movementId", "movementDetailId", "costMethod",
                            "costResultVersion", "quantity", "oldAmount", "newAmount")) {
                        change.put(field, row.get(field));
                    }
                    change.put(prefix.equals("CSCOPE:") ? "amountPreserving" : "amountProven", 1);
                    changes.add(change);
                }
            }
        }
        Map<Long, JSONObject> references = new LinkedHashMap<>();
        snapshots.stream().filter(snapshot -> snapshot.getJSONArray("costReferences") != null)
                .forEach(snapshot -> snapshot.getJSONArray("costReferences").toJavaList(JSONObject.class)
                        .forEach(reference -> references.put(reference.getLong("settlementId"), reference)));
        for (Map<String, Object> change : changes) {
            JSONObject reference = references.get(new JSONObject(change).getLong("id"));
            if (reference == null) {
                throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
            }
            change.put("oldReferenceTenantId", reference.get("referenceTenantId"));
            change.put("oldReferenceOrgId", reference.get("referenceOrgId"));
            change.put("oldReferenceUnitCost", reference.get("unitCost"));
            if (prefix.equals("CPROVEN:")) {
                JSONObject row = new JSONObject(change);
                change.put("referenceId", reference.get("id"));
                change.put("referenceStatus", reference.get("status"));
                change.put("newReferenceUnitCost", row.getBigDecimal("oldAmount").compareTo(row.getBigDecimal("newAmount")) == 0
                        ? reference.get("unitCost") : MigrationCostProvenAmountPolicy.unitCost(
                        row.getBigDecimal("newAmount"), row.getBigDecimal("quantity")));
            }
        }
        // 专项需要订正全部账的范围证明；远端仅接收金额或零范围实际变化的引用。
        changes.removeIf(change -> {
            JSONObject value = new JSONObject(change);
            return value.getBigDecimal("oldAmount").compareTo(value.getBigDecimal("newAmount")) == 0
                    && Objects.equals(value.getLong("oldReferenceTenantId"), task.getTenantId())
                    && Objects.equals(value.getLong("oldReferenceOrgId"), task.getOrgId());
        });
        request.setChanges(changes);
        // 旧请求继续省略新增字段，保持已持久化原页摘要；在途订正与引用共用CPROVEN回执。
        if (!transitUpdates.isEmpty()) {
            request.setTransitIdentityUpdates(transitUpdates);
        }
        request.setRequestDigest(digestService.digestRequestCanonical(request, "requestDigest"));
        Map<String, Object> prior = mapper.intent(request);
        if (prior != null && (!Objects.equals(prior.get("inputDigest"), request.getInputDigest())
                || !Objects.equals(prior.get("requestDigest"), request.getRequestDigest()))) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        if (changes.isEmpty() && transitUpdates.isEmpty()) {
            if (prior != null) {
                throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
            }
            return null;
        }
        validateIdentity(task, request);
        // 2. 原意图在独立事务提交后才允许跨库写入；响应丢失仍沿原操作号核对/重试。
        if (receiptOnly && prior == null) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
        }
        intentService.stage(request);
        var receipt = client.algorithmCostReceipt(request);
        if (receipt == null || !receipt.isSuccess() || receipt.getData() == null) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
        }
        if (receipt.getData().isEmpty() && !receiptOnly) {
            receipt = client.correctAlgorithmCosts(request);
        }
        if (receipt == null || !receipt.isSuccess() || !Objects.equals(receipt.getData(), request.getRequestDigest())) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
        }
        log.info("算法成本引用已由原回执确认 task={} cursor={} digest={}",
                task.getId(), task.getCursorId(), request.getRequestDigest());
        return request;
    }

    /**
     * 远端先提交而ERP回滚后，沿持久化原意图验真回执，再投影原引用供同页重建。
     * 不接受无回执、变更后的金额或任意跨租户引用，也不把远端已写误判成来源变化。
     *
     * @param task 原任务及游标
     * @param snapshots 刚读取的原页完整事实
     * @return 仅在原回执确证且ERP尚未订正时恢复原引用前值的快照
     */
    public List<JSONObject> restoreKnownReferences(InventoryRepairTask task, List<JSONObject> snapshots) {
        // 1. 原执行页才核持久化请求；预检不涉及派发或意图。
        log.debug("核对算法页原引用 task={} cursor={}", task.getId(), task.getCursorId());
        if (!Objects.equals(task.getMode(), 1)) {
            return snapshots;
        }
        AlgorithmCostRepairReqDto request = originalRequest(task);
        if (request == null) {
            return snapshots;
        }
        var receipt = client.algorithmCostReceipt(request);
        if (receipt != null && receipt.isSuccess() && "".equals(receipt.getData())) {
            // 空回执不能证明未执行。只有原页完整事实仍等于已持久化摘要才可沿原号争用唯一键。
            if (!Objects.equals(request.getInputDigest(), digestService.digest(snapshots))) {
                throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
            }
            return snapshots;
        }
        if (receipt == null || !receipt.isSuccess() || !Objects.equals(receipt.getData(), request.getRequestDigest())) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
        }
        // 2. 仅投影原回执中已提交且ERP尚未归集的引用，最终仍校验原完整摘要。
        Map<Long, JSONObject> changes = new LinkedHashMap<>();
        request.getChanges().forEach(row -> changes.put(new JSONObject(row).getLong("id"), new JSONObject(row)));
        for (JSONObject snapshot : snapshots) {
            Map<Long, JSONObject> local = new LinkedHashMap<>();
            snapshot.getJSONArray("settlements").toJavaList(JSONObject.class).forEach(row -> local.put(row.getLong("id"), row));
            for (Object value : snapshot.getJSONArray("costReferences")) {
                JSONObject reference = (JSONObject) value;
                JSONObject change = changes.get(reference.getLong("settlementId"));
                JSONObject settlement = local.get(reference.getLong("settlementId"));
                if (change == null || settlement == null || JSON.parseObject(settlement.getString("payload"))
                        .get(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD) != null) {
                    continue;
                }
                if (settlement.getBigDecimal("amount").compareTo(change.getBigDecimal("oldAmount")) != 0
                        || reference.getBigDecimal("amount").compareTo(change.getBigDecimal("newAmount")) != 0
                        || reference.getBigDecimal("unitCost").compareTo(change.getBigDecimal(
                        request.getOperationId().startsWith("CPROVEN:") ? "newReferenceUnitCost" : "oldReferenceUnitCost")) != 0
                        || !Objects.equals(reference.getLong("referenceTenantId"), task.getTenantId())
                        || !Objects.equals(reference.getLong("referenceOrgId"), task.getOrgId())) {
                    throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
                }
                reference.put("amount", change.get("oldAmount"));
                reference.put("unitCost", change.get("oldReferenceUnitCost"));
                reference.put("referenceTenantId", change.get("oldReferenceTenantId"));
                reference.put("referenceOrgId", change.get("oldReferenceOrgId"));
            }
            restoreTransitIdentity(snapshot, request);
        }
        return snapshots;
    }

    /**
     * 已提交回执才允许把远端在途的四个订正字段投影回原像；真实行仍由最终整页摘要核对。
     */
    private void restoreTransitIdentity(JSONObject snapshot, AlgorithmCostRepairReqDto request) {
        if (request.getTransitIdentityUpdates() == null || request.getTransitIdentityUpdates().isEmpty()
                || snapshot.getJSONArray("transferTransits") == null
                || !snapshot.getJSONArray("settlements").isEmpty()
                && snapshot.getJSONArray("settlements").toJavaList(JSONObject.class).stream().allMatch(row ->
                JSON.parseObject(row.getString("payload")).get(MigrationAlgorithmCostRepairPlanner.CORRECTION_FIELD) != null)) {
            return;
        }
        for (Map<String, Object> value : request.getTransitIdentityUpdates()) {
            JSONObject update = new JSONObject(value);
            List<JSONObject> matches = snapshot.getJSONArray("transferTransits").toJavaList(JSONObject.class).stream()
                    .filter(row -> Objects.equals(row.getLong("transitId"), update.getLong("transitId"))).toList();
            if (matches.isEmpty()) {
                continue;
            }
            if (matches.size() != 1) {
                throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
            }
            JSONObject row = matches.get(0);
            if (!List.of("movementId", "movementDetailId", "mapId", "migrationDetailId", "migrationBatchId",
                    "pdId", "skuPdId", "billId", "lineId", "sourceWarehouseId", "destinationWarehouseId").stream()
                    .allMatch(key -> Objects.equals(row.getLong(key), update.getLong(key)))
                    || !Objects.equals(row.getString("sourcePayloadDigest"), update.getString("sourcePayloadDigest"))
                    || !Objects.equals(row.getInteger("warehouseType"), update.getInteger("newWarehouseType"))
                    || !Objects.equals(row.getInteger("movementWarehouseType"), update.getInteger("newWarehouseType"))
                    || !Objects.equals(row.getLong("version"), update.getLong("oldTransitVersion") + 1)
                    || !Objects.equals(row.getLong("movementDetailVersion"), update.getLong("oldMovementDetailVersion") + 1)) {
                throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
            }
            row.put("warehouseType", update.get("oldWarehouseType"));
            row.put("movementWarehouseType", update.get("oldWarehouseType"));
            row.put("version", update.get("oldTransitVersion"));
            row.put("movementDetailVersion", update.get("oldMovementDetailVersion"));
        }
    }

    private void validateIdentity(InventoryRepairTask task, AlgorithmCostRepairReqDto request) {
        if (!Objects.equals(request.getTaskId(), task.getId()) || !Objects.equals(request.getCursorId(), task.getCursorId())
                || !Objects.equals(request.getTenantId(), task.getTenantId()) || !Objects.equals(request.getOrgId(), task.getOrgId())
                || !(Objects.equals(request.getOperationId(), "CSCOPE:" + task.getId() + ":" + task.getCursorId())
                || Objects.equals(request.getOperationId(), "CPROVEN:" + task.getId() + ":" + task.getCursorId()))
                || request.getChanges() == null || (request.getChanges().isEmpty()
                && (request.getTransitIdentityUpdates() == null || request.getTransitIdentityUpdates().isEmpty()))
                || request.getChanges().stream().map(JSONObject::new).anyMatch(row -> !validCommandRow(request, row))
                || request.getTransitIdentityUpdates() != null && (!request.getOperationId().startsWith("CPROVEN:")
                || request.getTransitIdentityUpdates().size() > 100
                || request.getTransitIdentityUpdates().stream().map(JSONObject::new).anyMatch(row -> !validTransitCommandRow(row))
                || request.getTransitIdentityUpdates().stream().map(JSONObject::new).map(row -> row.getLong("transitId"))
                .distinct().count() != request.getTransitIdentityUpdates().size()
                || request.getTransitIdentityUpdates().stream().map(JSONObject::new).map(row -> row.getLong("movementDetailId"))
                .distinct().count() != request.getTransitIdentityUpdates().size())
                || !Objects.equals(request.getRequestDigest(), digestService.digestRequestCanonical(request, "requestDigest"))) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
    }

    /**
     * 持久化意图必须保有完整行身份、原版本和来源摘要；具体事实由原规划及WMS复读共同证明。
     */
    private boolean validTransitCommandRow(JSONObject row) {
        return List.of("transitId", "movementId", "movementDetailId", "mapId", "migrationDetailId", "migrationBatchId",
                "pdId", "skuPdId", "billId", "lineId", "sourceOutboundId", "sourceOutboundMovementDetailId",
                "sourceReceiptMovementDetailId", "sourceObdId", "sourceIbdId", "provenSourceWarehouseId", "provenDestinationWarehouseId")
                .stream().allMatch(key -> row.getLong(key) != null && row.getLong(key) > 0)
                && List.of("oldTransitVersion", "oldMovementDetailVersion", "sourceWarehouseId", "destinationWarehouseId")
                .stream().allMatch(key -> row.getLong(key) != null && row.getLong(key) >= 0)
                && Objects.equals(row.getInteger("oldWarehouseType"), 1)
                && row.getInteger("newWarehouseType") != null && row.getInteger("newWarehouseType") > 1
                && row.getBigDecimal("quantity") != null && row.getBigDecimal("quantity").signum() > 0
                && row.getString("sourcePayloadDigest") != null && row.getString("sourcePayloadDigest").matches("[0-9a-f]{64}");
    }

    private boolean validCommandRow(AlgorithmCostRepairReqDto request, JSONObject row) {
        if (row.getBigDecimal("oldAmount") == null || row.getBigDecimal("newAmount") == null) {
            return false;
        }
        if (request.getOperationId().startsWith("CSCOPE:")) {
            return Objects.equals(row.getInteger("amountPreserving"), 1)
                    && row.getBigDecimal("oldAmount").compareTo(row.getBigDecimal("newAmount")) == 0;
        }
        return Objects.equals(row.getInteger("amountProven"), 1) && row.get("amountPreserving") == null
                && row.getLong("referenceId") != null && row.getLong("referenceId") > 0
                && Objects.equals(row.getInteger("referenceStatus"), 1)
                && row.getBigDecimal("newReferenceUnitCost") != null;
    }

    /**
     * 同页只能有一个稳定协议。缺失载荷、双协议或旧CVAL均不推测新命令。
     */
    private AlgorithmCostRepairReqDto originalRequest(InventoryRepairTask task) {
        AlgorithmCostRepairReqDto scope = key(task, "CSCOPE:");
        AlgorithmCostRepairReqDto proven = key(task, "CPROVEN:");
        Map<String, Object> scopeIntent = mapper.intent(scope);
        Map<String, Object> provenIntent = mapper.intent(proven);
        if (scopeIntent != null && provenIntent != null || mapper.intent(key(task, "CVAL:")) != null) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        if (scopeIntent == null && provenIntent == null) {
            return null;
        }
        String payload = mapper.payload(scopeIntent != null ? scope : proven);
        if (payload == null) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
        AlgorithmCostRepairReqDto request = JSON.parseObject(payload, AlgorithmCostRepairReqDto.class);
        validateIdentity(task, request);
        return request;
    }

    /**
     * 停止后只使用原持久化命令封存，不重建来源或派发新业务。
     *
     * @param task 已授权原在途页
     * @return 已提交需继续本地归集为true；未派发或已永久取消为false
     */
    public boolean sealStopped(InventoryRepairTask task) {
        // 1. 只读取原持久化请求，停止后不能重建新命令。
        log.info("封存算法页原命令 task={} cursor={}", task.getId(), task.getCursorId());
        requireAmountPreservingIntent(task);
        AlgorithmCostRepairReqDto request = originalRequest(task);
        if (request == null) {
            return false;
        }
        // 2. WMS唯一键屏障证明提交或永久取消；本地不能根据超时自行收尾。
        var receipt = client.sealAlgorithmCosts(request);
        if (receipt == null || !receipt.isSuccess()) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
        }
        if (Objects.equals(receipt.getData(), request.getRequestDigest())) {
            return true;
        }
        if (!Objects.equals(receipt.getData(), "CANCELLED:" + request.getRequestDigest())) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_REMOTE_UNKNOWN");
        }
        intentService.cancel(request);
        return false;
    }

    /**
     * 与ERP业务、对象审计及页游标同事务归集；失败必须回滚整页。
     *
     * @param request 原已确认请求，无远程变化时为null
     */
    public void confirm(AlgorithmCostRepairReqDto request) {
        if (request != null && mapper.confirm(request) != 1) {
            throw new IllegalStateException("REPAIR_COST_VALUATION_INTENT_CONFLICT");
        }
    }

    private AlgorithmCostRepairReqDto key(InventoryRepairTask task, String prefix) {
        AlgorithmCostRepairReqDto key = new AlgorithmCostRepairReqDto();
        key.setOperationId(prefix + task.getId() + ":" + task.getCursorId());
        key.setTaskId(task.getId());
        key.setCursorId(task.getCursorId());
        key.setTenantId(task.getTenantId());
        key.setOrgId(task.getOrgId());
        return key;
    }
}
