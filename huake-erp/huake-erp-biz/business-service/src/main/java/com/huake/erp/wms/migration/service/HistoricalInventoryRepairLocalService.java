package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.MigrationPickingOriginRepairMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ERP本地补修分派与电商来源装载，沿用业务服务的事务及计算，不新增异步执行器。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class HistoricalInventoryRepairLocalService {

    private final MigrationDocumentBatchRepairService documentRepairService;
    private final MigrationCostRepairTaskService costRepairService;
    private final MigrationEcommerceRepairScopeService ecommerceScopeService;
    private final MigrationWmsClient wmsClient;
    private final MigrationOwnershipSourceRepairService ownershipSourceService;
    private final MigrationPickingOriginRepairMapper pickingOriginMapper;

    /**
     * 新类型3先只读定位完整组，再批量核实ERP原单；旧规划版本返回空范围并保持原行为。
     *
     * @param request 本页稳定身份，回执核对不调用本方法
     */
    public void loadPickingScope(InventoryRepairBatchReqDto request) {
        var result = wmsClient.pickingOrigins(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new IllegalStateException("REPAIR_SOURCE_READ_FAILED_BEFORE_DISPATCH");
        }
        loadPickingVersion(request, result.getData());
        List<Long> ids = result.getData().stream().map(row -> row.get("packing_id")).filter(Objects::nonNull)
                .map(value -> Long.valueOf(value.toString())).filter(id -> id > 0).distinct().sorted().toList();
        List<Long> ecommerceIds = result.getData().stream().filter(row ->
                        List.of("135", "136").contains(String.valueOf(row.get("business_bill_type"))))
                .map(row -> row.get("business_line_id")).filter(Objects::nonNull)
                .map(value -> Long.valueOf(value.toString())).distinct().sorted().toList();
        List<Map<String, Object>> origins = new ArrayList<>();
        if (!ids.isEmpty()) {
            origins.addAll(pickingOriginMapper.origins(request, ids));
        }
        if (!ecommerceIds.isEmpty()) {
            origins.addAll(pickingOriginMapper.ecommerceLines(request, ecommerceIds));
        }
        if (request.getPickingPlanVersion() != null && request.getPickingPlanVersion() >= 7
                && !result.getData().isEmpty()) {
            // 新版本只读追加归档原单及真实引用证据，旧预检/未知执行页不改变原载荷摘要。
            origins.addAll(pickingOriginMapper.outboundOrigins(request, result.getData()));
            origins.addAll(archiveReferences(request, result.getData()));
        }
        request.setPickingOrigins(origins);
        log.debug("拣货原单来源已批量核实，taskId={}，packingBills={}，facts={}",
                request.getTaskId(), ids.size(), request.getPickingOrigins().size());
    }

    /**
     * Feign服务端修改入参不会回传，只有原页权威范围明确携带版本时才启用新增取证。
     *
     * @param request ERP即将派发的同页载荷
     * @param scope WMS按固化预检版本返回的原单范围
     */
    private void loadPickingVersion(InventoryRepairBatchReqDto request, List<Map<String, Object>> scope) {
        List<Integer> versions = scope.stream().map(row -> row.get("picking_plan_version")).filter(Objects::nonNull)
                .map(value -> Integer.valueOf(value.toString())).distinct().toList();
        if (versions.isEmpty()) {
            return;
        }
        if (versions.size() != 1 || versions.get(0) < 7
                || scope.stream().anyMatch(row -> row.get("picking_plan_version") == null)
                || (request.getPickingPlanVersion() != null
                && !Objects.equals(request.getPickingPlanVersion(), versions.get(0)))) {
            throw new IllegalStateException("REPAIR_PICKING_PLAN_VERSION_CONFLICT");
        }
        request.setPickingPlanVersion(versions.get(0));
    }

    /**
     * LOCATE仅筛取可能包含原身份的JSON，逐叶核实后才输出引用；坏结构保守保留待核。
     *
     * @param request 固化认证租户组织
     * @param scope WMS当前页流水、正拣、请求及操作身份
     * @return 确认的真实引用及无法安全排除的坏结构候选
     */
    private List<Map<String, Object>> archiveReferences(InventoryRepairBatchReqDto request,
                                                       List<Map<String, Object>> scope) {
        Map<String, Set<String>> identities = scope.stream().collect(Collectors.toMap(
                row -> String.valueOf(row.get("id")), this::archiveIdentities, (left, right) -> {
                    left.addAll(right);
                    return left;
                }));
        List<Map<String, Object>> result = new ArrayList<>();
        List<Map<String, Object>> candidates = pickingOriginMapper.archiveReferences(request, scope);
        for (Map<String, Object> candidate : candidates) {
            if (!"1".equals(String.valueOf(candidate.get("referenceStructured")))) {
                result.add(candidate);
                continue;
            }
            try {
                Object payload = JSON.parse(String.valueOf(candidate.get("referenceValue")));
                if (containsArchiveIdentity(payload,
                        identities.getOrDefault(String.valueOf(candidate.get("movement_detail_id")), Set.of()), 0)) {
                    result.add(candidate);
                }
            } catch (JSONException | IllegalArgumentException exception) {
                Map<String, Object> uncertain = new LinkedHashMap<>(candidate);
                uncertain.put("referenceUncertain", true);
                result.add(uncertain);
                log.warn("归档引用候选结构损坏，保留阻塞，sourceTable={}，sourceId={}，field={}",
                        candidate.get("sourceTable"), candidate.get("sourceId"), candidate.get("referenceField"));
            }
        }
        return result;
    }

    /**
     * 五种身份都以精确字符串参与核验，不将BIGINT转为浮点值。
     *
     * @param row WMS提供的同组身份
     * @return 可被下游引用的原流水、正拣、请求和操作身份
     */
    private Set<String> archiveIdentities(Map<String, Object> row) {
        return List.of("id", "movement_id", "picking_id", "request_id", "operation_id").stream()
                .map(row::get).filter(Objects::nonNull).map(Object::toString)
                .filter(value -> !value.isBlank() && !"0".equals(value)).collect(Collectors.toSet());
    }

    /**
     * 对JSON对象键、数组及嵌套JSON字符串递归核实完整身份，排除长数字包含和备注子串误命中。
     *
     * @param value 当前JSON节点
     * @param identities 原事实五种精确身份
     * @param depth 当前结构深度，超深候选保留阻塞而非冒险忽略
     * @return 是否确有原身份引用
     */
    private boolean containsArchiveIdentity(Object value, Set<String> identities, int depth) {
        if (depth > 64) {
            throw new IllegalArgumentException("REPAIR_ARCHIVE_REFERENCE_STRUCTURE_TOO_DEEP");
        }
        if (value instanceof Map<?, ?> object) {
            return object.entrySet().stream().anyMatch(entry -> identities.contains(String.valueOf(entry.getKey()))
                    || containsArchiveIdentity(entry.getValue(), identities, depth + 1));
        }
        if (value instanceof Iterable<?> array) {
            for (Object item : array) {
                if (containsArchiveIdentity(item, identities, depth + 1)) {
                    return true;
                }
            }
            return false;
        }
        if (value == null) {
            return false;
        }
        String text = value instanceof Number number
                ? new BigDecimal(number.toString()).stripTrailingZeros().toPlainString() : value.toString();
        if (identities.contains(text)) {
            return true;
        }
        if (value instanceof String && (text.startsWith("{") || text.startsWith("[") || text.startsWith("\""))) {
            return containsArchiveIdentity(JSON.parse(text), identities, depth + 1);
        }
        return false;
    }

    /**
     * 判断写入事务是否完全位于ERP。
     *
     * @param type 补修类型
     * @return 是否使用ERP本地事务与审计
     */
    public boolean isLocal(int type) {
        return type == 1 || type == 2 || type == 6 || type == 7;
    }

    /**
     * 类型6算法页有先持久化的独立命令，允许沿原身份收敛；旧本地任务保持原保护。
     *
     * @param task 原待核对页
     * @param scope 固化范围
     * @return 是否为独立算法订正页
     */
    public boolean algorithmPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        return Objects.equals(task.getRepairType(), 6) && List.of(2).equals(scope.getSteps());
    }

    /**
     * 本地业务变更与对象审计、任务游标由被调用服务在同一事务提交。
     *
     * @param task  当前页任务
     * @param scope 任务持久化范围
     * @return 已提交的本页结果
     */
    public InventoryRepairBatchRespDto processPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        log.info("开始ERP本地补修页，taskId={}，type={}，cursor={}", task.getId(), task.getRepairType(), task.getCursorId());
        return switch (task.getRepairType()) {
            case 1, 2 -> documentRepairService.processPage(task, scope);
            case 6, 7 -> costRepairService.processPage(task, scope);
            default -> throw new IllegalArgumentException("REPAIR_LOCAL_TYPE_INVALID");
        };
    }

    /**
     * 停止后沿原意图核实WMS提交或永久取消，不派发新的订正。
     *
     * @param task 已授权并持锁的原页
     * @return 原WMS是否已提交
     */
    public boolean sealStoppedAlgorithmPage(InventoryRepairTask task) {
        return costRepairService.sealStoppedAlgorithmPage(task);
    }

    /**
     * 只归集已证明WMS提交的原算法页，业务、审计及游标同事务。
     *
     * @param task 已重新领取的原页
     * @param scope 固化范围
     */
    public void acceptKnownAlgorithmPage(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        costRepairService.acceptKnownAlgorithmPage(task, scope);
    }

    /**
     * 为电商执行页装载ERP权威行映射；查询已提交回执不重新装载来源。
     *
     * @param request 当前页稳定身份和范围
     */
    public void loadEcommerceScope(InventoryRepairBatchReqDto request) {
        request.setEcommerceItems(ecommerceScopeService.load(request));
    }

    /**
     * 类型8首阶段先只读定位WMS余额组，再一次批量核实ERP原冻结和行锚。
     *
     * @param request 当前页稳定身份；回执恢复不重新装载证据
     */
    public void loadAllocationScope(InventoryRepairBatchReqDto request) {
        var result = wmsClient.allocationOrigins(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new IllegalStateException("REPAIR_ALLOCATION_ORIGIN_QUERY_FAILED");
        }
        request.setAllocationOrigins(ecommerceScopeService.allocationOrigins(request, result.getData()));
    }

    /**
     * 装载旧入库专项标记，公共来源不得因后续订单占用变成专项。
     *
     * @param request 当前页稳定身份和范围；回执恢复不调用本方法
     */
    public void loadOwnershipScope(InventoryRepairBatchReqDto request) {
        var result = wmsClient.ownershipOrigins(request);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new IllegalStateException("REPAIR_OWNERSHIP_ORIGIN_QUERY_FAILED");
        }
        request.setOwnershipOrigins(ownershipSourceService.resolve(request, result.getData()));
    }
}
