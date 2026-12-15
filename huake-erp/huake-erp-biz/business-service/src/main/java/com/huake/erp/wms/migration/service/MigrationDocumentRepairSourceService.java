package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExternalBatchSystemBatchDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchQueryScopeDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairData;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;

/**
 * 补修只读来源查询，复用 WMS 事实查询契约；不调用线上持久化或自动租户 Mapper。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationDocumentRepairSourceService {
    private final WmsInvRemoteQueryService inventoryQueryService;
    private final WmsActualReceiptPositionAssembler receiptAssembler;
    @Resource
    private RemoteWmsQueryService remoteQueryService;

    /**
     * 查询一张完成退货入库单的净实收，保留反向事实和完整仓位批次身份。
     *
     * @param task     任务范围
     * @param target   入库单快照
     * @param products 入库产品行
     * @return 净实收证据
     */
    public List<Map<String, Object>> completed(InventoryRepairTask task, Map<String, Object> target,
                                               List<Map<String, Object>> products) {
        List<WmsActualReceiptProductLineReqVo> lines = products.stream().map(product ->
                WmsActualReceiptProductLineReqVo.of(id(product, "id"), id(product, "pdId"), id(product, "skuPdId"))).toList();
        List<ActualReceiptRespDto> facts = receiptAssembler.queryActualReceipts(WmsActualReceiptPositionQueryReqVo.ofInbound(
                task.getOrgId(), 116, id(target, "id"), (String) target.get("billCode"), id(target, "createBy"), lines));
        return completedFacts(facts);
    }

    /**
     * 同一组织一页入库单合并查询实收，复合请求键只用于拆分响应，不进入持久化证据。
     *
     * @param task     任务租户组织范围
     * @param entries  本时点完整入库单身份
     * @param products 按入库单索引的规范产品行
     * @return 入库单 ID 对应的完整净实收证据；重复事实不去重
     */
    public Map<Long, List<Map<String, Object>>> completedPage(InventoryRepairTask task,
                                                              List<Map<String, Object>> entries, Map<Long, List<Map<String, Object>>> products) {
        log.debug("开始退货整页实收取证，taskId={}，entryCount={}", task.getId(), entries.size());
        // 1. 每个查询项同时携带单据类型、单据ID、产品行和SKU，禁止跨单串证。
        Map<String, ActualReceiptQueryItemDto> queries = new LinkedHashMap<>();
        Map<Long, List<ActualReceiptRespDto>> factsByEntry = new LinkedHashMap<>();
        for (Map<String, Object> entry : entries) {
            Long entryId = id(entry, "id");
            if (factsByEntry.putIfAbsent(entryId, new ArrayList<>()) != null) {
                throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
            }
            InboundBillInfoDto bill = new InboundBillInfoDto();
            bill.setInboundBillType(116);
            bill.setInboundBillId(entryId);
            bill.setInboundBillCode((String) entry.get("billCode"));
            bill.setInboundBillCreatorId(id(entry, "createBy"));
            for (Map<String, Object> product : products.getOrDefault(entryId, List.of())) {
                ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
                item.setRequestKey(entryId + ":" + id(product, "id"));
                item.setInboundBill(bill);
                item.setInboundBillProductId(id(product, "id"));
                item.setPdId(id(product, "pdId"));
                item.setSkuPdId(id(product, "skuPdId"));
                if (queries.putIfAbsent(item.getRequestKey(), item) != null) {
                    throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
                }
            }
        }
        // 2. 有界分包是远程参数批量，不对结果分页或截断；每次调用重新取证，不跨时点缓存。
        List<ActualReceiptQueryItemDto> items = new ArrayList<>(queries.values());
        for (int start = 0; start < items.size(); start += 500) {
            ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
            request.setOrgId(task.getOrgId());
            request.setItems(items.subList(start, Math.min(start + 500, items.size())));
            Map<String, ActualReceiptQueryItemDto> requested = request.getItems().stream()
                    .collect(Collectors.toMap(ActualReceiptQueryItemDto::getRequestKey, Function.identity()));
            for (ActualReceiptRespDto fact : requireEvidence(remoteQueryService.actualReceiptBatchQuery(request))) {
                ActualReceiptQueryItemDto item = requested.get(fact.getRequestKey());
                validateReceiptIdentity(fact, item);
                // 恢复原单产品键，保持预检、执行及旧版审计摘要完全相同。
                fact.setRequestKey(String.valueOf(item.getInboundBillProductId()));
                factsByEntry.get(item.getInboundBill().getInboundBillId()).add(fact);
            }
        }
        Map<Long, List<Map<String, Object>>> result = new LinkedHashMap<>();
        factsByEntry.forEach((entryId, facts) -> result.put(entryId, completedFacts(facts)));
        log.debug("退货整页实收取证完成，taskId={}，entryCount={}，queryItems={}", task.getId(), entries.size(), items.size());
        return result;
    }

    /**
     * 返回只能命中本包的单据和行锚；产品/SKU沿用原契约的非空过滤，空身份留给原计划器诊断。
     */
    private void validateReceiptIdentity(ActualReceiptRespDto fact, ActualReceiptQueryItemDto item) {
        if (item == null || !Boolean.TRUE.equals(fact.getFound())
                || !Objects.equals(fact.getExecutionLineId(), item.getInboundBillProductId())
                || item.getPdId() != null && !Objects.equals(fact.getPdId(), item.getPdId())
                || item.getSkuPdId() != null && !Objects.equals(fact.getSkuPdId(), item.getSkuPdId())) {
            throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
        }
        boolean execution = fact.getExecutionBill() != null
                && Objects.equals(fact.getExecutionBill().getExecutionBillType(), 116)
                && Objects.equals(fact.getExecutionBill().getExecutionBillId(), item.getInboundBill().getInboundBillId());
        boolean direct = (fact.getExecutionBill() == null || Objects.equals(fact.getExecutionBill().getExecutionBillType(), 0)
                && Objects.equals(fact.getExecutionBill().getExecutionBillId(), 0L))
                && fact.getInboundBill() != null && Objects.equals(fact.getInboundBill().getInboundBillType(), 116)
                && Objects.equals(fact.getInboundBill().getInboundBillId(), item.getInboundBill().getInboundBillId());
        if (!execution && !direct) {
            throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
        }
    }

    /**
     * 补修要求明确成功且非空载荷；合法空列表表示查无，null不能证明没有事实。
     */
    private <T> List<T> requireEvidence(BaseResult<List<T>> response) {
        if (response == null || !response.isSuccess() || response.getData() == null
                || response.getData().stream().anyMatch(Objects::isNull)) {
            throw new IllegalStateException("REPAIR_REMOTE_SOURCE_RESPONSE_INVALID");
        }
        return response.getData();
    }

    /**
     * 净实收计算与逐单查询共用，保留重复、逆向事实和原审计排序。
     */
    private List<Map<String, Object>> completedFacts(List<ActualReceiptRespDto> facts) {
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        Map<String, List<String>> sourceFactsByGroup = new LinkedHashMap<>();
        List<Map<String, Object>> invalidFacts = new ArrayList<>();
        for (ActualReceiptRespDto fact : facts) {
            if (!Boolean.TRUE.equals(fact.getFound())) {
                continue;
            }
            Map<String, Object> row = JSON.parseObject(JSON.toJSONString(fact));
            String sourceSnapshot = JSON.toJSONString(DocumentRepairData.canonical(List.of(row)).get(0));
            row.put("productId", fact.getRequestKey() == null ? null : Long.valueOf(fact.getRequestKey()));
            List<Map<String, Object>> problems = receiptProblems(fact, row);
            if (!problems.isEmpty()) {
                row.put("sourceIssues", problems);
                invalidFacts.add(row);
                continue;
            }
            List<String> keys = List.of("productId", "pdId", "skuPdId", "warehouseId", "positionId",
                    "systemBatchNo", "systemBatchType", "externalBatchNo", "productionDate", "expiryDate");
            String key = JSON.toJSONString(DocumentRepairData.project(row, keys));
            Map<String, Object> group = grouped.computeIfAbsent(key, ignored -> {
                Map<String, Object> value = new LinkedHashMap<>(DocumentRepairData.project(row, keys));
                value.put("quantity", BigDecimal.ZERO);
                value.put("receiptBatchKey", null);
                value.put("originalOutboundIds", new ArrayList<Long>());
                value.put("originalOutboundComplete", true);
                return value;
            });
            if (Objects.equals(fact.getActionType(), 3)) {
                Object old = group.get("receiptBatchKey");
                if (old != null && !Objects.equals(old, fact.getReceiptBatchKey())) {
                    DocumentRepairDiagnostics.addSourceProblem(group,
                            DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_BATCH_AMBIGUOUS", row,
                                    "receiptBatchKey", old, fact.getReceiptBatchKey(), "同身份正向实收对应多个批次键，核对事实后重新预检。"));
                }
                group.put("receiptBatchKey", fact.getReceiptBatchKey());
            }
            @SuppressWarnings("unchecked")
            List<Long> originalIds = (List<Long>) group.get("originalOutboundIds");
            Long originalId = fact.getOriginalOutboundInventoryDetailId();
            if (Objects.equals(fact.getActionType(), 3) && (originalId == null || originalId <= 0)) {
                group.put("originalOutboundComplete", false);
            }
            if (Objects.equals(fact.getActionType(), 3) && originalId != null && originalId > 0 && !originalIds.contains(originalId)) {
                originalIds.add(originalId);
                originalIds.sort(Long::compareTo);
            }
            List<String> sourceFacts = sourceFactsByGroup.computeIfAbsent(key, ignored -> new ArrayList<>());
            sourceFacts.add(sourceSnapshot);
            group.put("sourceFacts", sourceFacts);
            BigDecimal delta = Objects.equals(fact.getActionType(), 3) ? fact.getQuantity() : fact.getQuantity().negate();
            group.put("quantity", DocumentRepairData.quantity(group).add(delta));
        }
        // 每组仅排序一次，保留原摘要顺序，避免每追加一条事实都复制整个累计 JSON。
        sourceFactsByGroup.values().forEach(values -> values.sort(Comparator.naturalOrder()));
        List<Map<String, Object>> result = new ArrayList<>(invalidFacts);
        for (Map<String, Object> row : grouped.values()) {
            if (DocumentRepairData.quantity(row).signum() < 0) {
                DocumentRepairDiagnostics.addSourceProblem(row,
                        DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_NEGATIVE_NET", row,
                                "quantity", row.get("quantity"), row.get("sourceFacts"), "核对正逆实收事实，负净量不能作为补修来源。"));
            }
            if (DocumentRepairData.quantity(row).signum() > 0 || row.containsKey("sourceIssues")) {
                result.add(row);
            }
        }
        return result.stream().sorted(Comparator.comparing(JSON::toJSONString)).toList();
    }

    private List<Map<String, Object>> receiptProblems(ActualReceiptRespDto fact, Map<String, Object> row) {
        List<Map<String, Object>> problems = new ArrayList<>();
        if (!Objects.equals(fact.getActionType(), 3) && !Objects.equals(fact.getActionType(), 4)) {
            problems.add(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_ACTION_INVALID", row,
                    "actionType", fact.getActionType(), null, "核对实收动作，补修仅接受正向3和逆向4。"));
        }
        if (fact.getQuantity() == null || fact.getQuantity().signum() < 0) {
            problems.add(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_IDENTITY_INVALID", row,
                    "quantity", fact.getQuantity(), null, "核对正逆动作的非负数量，禁止丢弃异常事实后计算净量。"));
        }
        if (fact.getPositionId() == null) {
            problems.add(DocumentRepairDiagnostics.issue("SALE_RETURN_RECEIPT_IDENTITY_INVALID", row,
                    "positionId", null, null, "补齐真实实收仓位，禁止丢弃异常事实后计算净量。"));
        }
        return problems;
    }

    /**
     * 按已批量解析的销售单和售后补发 scope，一张退货单一次查询可退事实。
     *
     * @param task       任务范围
     * @param target     退货单
     * @param skus       SKU 产品身份
     * @param sourceRows 已批量装载的来源行
     * @return 按 FIFO 排序的完整候选
     */
    public List<Map<String, Object>> pending(InventoryRepairTask task, Map<String, Object> target,
                                             List<Map<String, Object>> skus, List<Map<String, Object>> sourceRows) {
        List<SaleReturnableShipmentBatchQueryScopeDto> scopes = new ArrayList<>();
        List<Map<String, Object>> invalidScopes = new ArrayList<>();
        for (Map<String, Object> sku : skus) {
            List<Map<String, Object>> matches = sourceRows.stream().filter(row ->
                    Objects.equals(id(row, "pdId"), id(sku, "pdId"))
                            && (row.get("skuPdId") == null || Objects.equals(id(row, "skuPdId"), id(sku, "skuPdId")))).toList();
            Map<String, Long> countByBill = matches.stream().collect(Collectors.groupingBy(row ->
                    row.get("businessBillType") + ":" + row.get("businessBillId"), Collectors.counting()));
            if (matches.isEmpty() || countByBill.values().stream().anyMatch(count -> count > 1)) {
                Map<String, Object> invalid = new LinkedHashMap<>(sku);
                invalid.put("sourceIssues", List.of(DocumentRepairDiagnostics.issue(
                        "SALE_RETURN_OUTBOUND_SCOPE_MISSING_OR_AMBIGUOUS", sku, "outboundScope", sku, matches,
                        "核对销售或售后补发来源，补齐唯一业务范围后重新预检。")));
                invalidScopes.add(invalid);
                continue;
            }
            for (Map<String, Object> row : matches) {
                SaleReturnableShipmentBatchQueryScopeDto scope = new SaleReturnableShipmentBatchQueryScopeDto();
                scope.setBusinessBillType(id(row, "businessBillType").intValue());
                scope.setBusinessBillId(id(row, "businessBillId"));
                scope.setBusinessLineId(id(row, "businessLineId"));
                scope.setPdId(id(sku, "pdId"));
                scope.setSkuPdId(id(sku, "skuPdId"));
                scopes.add(scope);
            }
        }
        if (scopes.isEmpty()) {
            return invalidScopes;
        }
        SaleReturnableShipmentBatchQueryReqDto query = new SaleReturnableShipmentBatchQueryReqDto();
        query.setOrgId(task.getOrgId());
        query.setSaleReturnOrderId(id(target, "id"));
        query.setSaleType(id(target, "saleType").intValue());
        query.setSaleId(id(target, "saleId"));
        if (Objects.equals(id(target, "sourceBillType"), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().longValue())) {
            query.setCurrentSourceAfterSalesOrderId(id(target, "sourceBillId"));
        }
        query.setSourceScopes(scopes);
        List<SaleReturnableShipmentBatchRespDto> facts = inventoryQueryService.saleReturnableShipmentBatchQuery(query);
        List<Map<String, Object>> result = new ArrayList<>(facts.stream()
                .sorted(Comparator.comparing(SaleReturnableShipmentBatchRespDto::getEarliestShipmentAt,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SaleReturnableShipmentBatchRespDto::getReturnableBatchKey,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .map(fact -> {
                    Map<String, Object> row = new LinkedHashMap<String, Object>(JSON.parseObject(JSON.toJSONString(fact)));
                    row.put("batchKey", fact.getReturnableBatchKey());
                    row.put("quantity", fact.getWmsReturnableQuantity());
                    return row;
                }).toList());
        result.addAll(invalidScopes);
        return result;
    }

    /**
     * 为确需空批次换键的入库单查询整单主流水和请求历史，净量为0不能证明无历史。
     *
     * @param task     任务范围
     * @param guards   已批量读取的入库状态、操作号和提交历史
     * @param products 完整且已规范产品身份的入库行
     * @return 含逐产品请求键的整单历史摘要及明确覆盖标志的保护证据
     */
    public List<Map<String, Object>> pendingAliasGuards(InventoryRepairTask task, List<Map<String, Object>> guards,
                                                        List<Map<String, Object>> products) {
        // 1. 本地执行状态或原始请求历史不完整时，保留未通过的保护证据。
        for (Map<String, Object> guard : guards) {
            guard.put("evidenceKind", "emptyBatchAliasGuard");
            guard.put("receiptsChecked", false);
            guard.put("hasReceiptHistory", false);
            if (!Objects.equals(id(guard, "billStatus"), 1L)
                    || !Objects.toString(guard.get("wmsInboundOperationId"), "").isBlank()
                    || !Objects.equals(id(guard, "submitSagaExists"), 0L)) {
                continue;
            }
            List<Map<String, Object>> entryProducts = DocumentRepairData.rows(products, "orderId", id(guard, "id"));
            if (entryProducts.isEmpty() || entryProducts.stream().anyMatch(product ->
                    product.get("identityIssue") != null || id(product, "pdId") == null || id(product, "skuPdId") == null)) {
                continue;
            }
            // 2. 显式使用整单历史保护契约，主流水缺明细、执行行错锚和未落流水请求都不能被漏掉。
            List<ActualReceiptRespDto> facts = queryAliasHistory(task, guard, entryProducts);
            guard.put("receiptFacts", facts.stream().map(JSON::toJSONString).sorted().toList());
            guard.put("hasReceiptHistory", facts.stream().anyMatch(fact -> fact != null && Boolean.TRUE.equals(fact.getFound())));
            guard.put("receiptsChecked", facts.size() == entryProducts.size()
                    && facts.stream().allMatch(fact -> fact != null
                    && Boolean.TRUE.equals(fact.getHistoryChecked()) && fact.getFound() != null)
                    && entryProducts.stream().allMatch(product -> facts.stream().anyMatch(fact ->
                    Objects.equals(fact.getRequestKey(), Objects.toString(product.get("id"))))));
        }
        log.debug("退货空批次换键保护取证完成，taskId={}，entryCount={}，checkedCount={}，historyCount={}", task.getId(), guards.size(),
                guards.stream().filter(row -> Boolean.TRUE.equals(row.get("receiptsChecked"))).count(),
                guards.stream().filter(row -> Boolean.TRUE.equals(row.get("hasReceiptHistory"))).count());
        return guards;
    }

    /**
     * 每个产品请求键覆盖同一整单历史查询；旧 WMS 或空响应不具备 historyChecked，不能通过保护。
     */
    private List<ActualReceiptRespDto> queryAliasHistory(InventoryRepairTask task, Map<String, Object> guard,
                                                         List<Map<String, Object>> products) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(116);
        bill.setInboundBillId(id(guard, "id"));
        List<ActualReceiptQueryItemDto> items = products.stream().map(product -> {
            ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
            item.setRequestKey(Objects.toString(product.get("id")));
            item.setInboundBill(bill);
            return item;
        }).toList();
        ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
        request.setOrgId(task.getOrgId());
        request.setHistoryGuard(true);
        request.setItems(items);
        return inventoryQueryService.actualReceiptBatchQuery(request);
    }

    /**
     * 调拨按原预留行锚查询实际分配，完成单也保留已完成分配；批次类型一次批量获取。
     *
     * @param task    任务范围
     * @param target  调拨出库单
     * @param details 全部关联明细，含旧克隆行
     * @return 分配事实
     */
    public List<Map<String, Object>> transfer(InventoryRepairTask task, Map<String, Object> target,
                                              List<Map<String, Object>> details) {
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(task.getOrgId());
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        bill.setBusinessBillId(id(target, "id"));
        query.setSourceBill(bill);
        query.setSkuPdIds(details.stream().map(row -> id(row, "skuPdId")).distinct().toList());
        query.setIncludeCompleted(true);
        List<AllocatedInventoryRespDto> allocations = inventoryQueryService.allocatedInventoryBatchQuery(query);
        List<Long> batchIds = allocations.stream().map(AllocatedInventoryRespDto::getExternalBatchId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, ExternalBatchSystemBatchDto> batches = batchIds.isEmpty() ? Map.of()
                : inventoryQueryService.externalBatchSystemBatchBatchQuery(batchIds).stream()
                .collect(Collectors.toMap(ExternalBatchSystemBatchDto::getExternalBatchId, Function.identity()));
        return transferFacts(allocations, batches);
    }

    /**
     * 保持逐单分配口径，仅将整页外部批次字典合并为一次查询。
     *
     * @param task    同一租户组织范围
     * @param targets 当前时点完整调拨单
     * @param details 各单选定明细
     * @return 按调拨单ID隔离的分配事实
     */
    public Map<Long, List<Map<String, Object>>> transferPage(InventoryRepairTask task,
                                                             List<Map<String, Object>> targets, Map<Long, List<Map<String, Object>>> details) {
        log.debug("开始调拨整页来源取证，taskId={}，billCount={}", task.getId(), targets.size());
        // 1. sourceBills合并会改变maxTargetAllocationQty口径和既有摘要，分配仍按单查询。
        Map<Long, List<AllocatedInventoryRespDto>> allocationsByBill = new LinkedHashMap<>();
        for (Map<String, Object> target : targets) {
            Long billId = id(target, "id");
            BusinessBillInfoDto bill = new BusinessBillInfoDto();
            bill.setBusinessBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
            bill.setBusinessBillId(billId);
            AllocatedInventoryBatchQueryReqDto request = new AllocatedInventoryBatchQueryReqDto();
            request.setOrgId(task.getOrgId());
            request.setSourceBill(bill);
            List<Long> skus = details.get(billId).stream().map(row -> id(row, "skuPdId")).distinct().toList();
            request.setSkuPdIds(skus);
            request.setIncludeCompleted(true);
            List<AllocatedInventoryRespDto> allocations = requireEvidence(remoteQueryService.allocatedInventoryBatchQuery(request));
            if (allocations.stream().anyMatch(row -> row.getReservationBill() == null
                    || !Objects.equals(row.getReservationBill().getReservationBillType(), bill.getBusinessBillType())
                    || !Objects.equals(row.getReservationBill().getReservationBillId(), billId)
                    || !skus.isEmpty() && !skus.contains(row.getSkuPdId()))) {
                throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
            }
            allocationsByBill.put(billId, allocations);
        }
        // 2. 相同批次只取一次字典，分配事实保留全部重复，不改变每单来源内容。
        List<Long> batchIds = allocationsByBill.values().stream().flatMap(List::stream)
                .map(AllocatedInventoryRespDto::getExternalBatchId).filter(Objects::nonNull).distinct().toList();
        Map<Long, ExternalBatchSystemBatchDto> batches = batchIds.isEmpty() ? Map.of()
                : requireEvidence(remoteQueryService.externalBatchSystemBatchBatchQuery(batchIds)).stream()
                .collect(Collectors.toMap(ExternalBatchSystemBatchDto::getExternalBatchId, Function.identity()));
        Map<Long, List<Map<String, Object>>> result = new LinkedHashMap<>();
        allocationsByBill.forEach((billId, allocations) -> result.put(billId, transferFacts(allocations, batches)));
        log.debug("调拨整页来源取证完成，taskId={}，billCount={}，batchCount={}", task.getId(), targets.size(), batchIds.size());
        return result;
    }

    /**
     * 分配事实与批次身份校验沿用逐单口径，缺字典仍作为阻塞证据。
     */
    private List<Map<String, Object>> transferFacts(List<AllocatedInventoryRespDto> allocations,
                                                    Map<Long, ExternalBatchSystemBatchDto> batches) {
        return allocations.stream().map(allocation -> {
            Map<String, Object> row = new LinkedHashMap<String, Object>(JSON.parseObject(JSON.toJSONString(allocation)));
            ExternalBatchSystemBatchDto batch = batches.get(allocation.getExternalBatchId());
            List<Map<String, Object>> problems = transferBatchProblems(row, batch);
            if (!problems.isEmpty()) {
                row.put("sourceIssues", problems);
            }
            row.put("systemBatchType", batch == null ? null : batch.getSystemBatchType());
            row.put("anchorId", allocation.getReservationBillLineId());
            row.put("quantity", allocation.getEffectiveAllocationQty());
            return row;
        }).sorted(Comparator.comparing(JSON::toJSONString)).toList();
    }

    private List<Map<String, Object>> transferBatchProblems(Map<String, Object> allocation, ExternalBatchSystemBatchDto batch) {
        List<Map<String, Object>> problems = new ArrayList<>();
        if (batch == null) {
            problems.add(DocumentRepairDiagnostics.issue("TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT", allocation,
                    "externalBatchId", allocation.get("externalBatchId"), null,
                    "来源行锚对应的外部批次不存在，核对引用并补齐完整证据。"));
            return problems;
        }
        Map<String, Object> identity = JSON.parseObject(JSON.toJSONString(batch));
        for (String field : List.of("pdId", "skuPdId", "systemBatchNo", "externalBatchNo")) {
            if (!DocumentRepairData.same(allocation, identity, List.of(field))) {
                problems.add(DocumentRepairDiagnostics.issue("TRANSFER_EXTERNAL_BATCH_IDENTITY_CONFLICT", allocation,
                        field, allocation.get(field), identity.get(field),
                        "来源行锚与外部批次字段不一致，核对真实分配身份；补齐前阻塞整组。"));
            }
        }
        return problems;
    }

}
