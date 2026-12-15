package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.ActualShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualShipmentQueryItemDto;
import com.huake.erp.wms.api.dto.ActualShipmentRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.wms.migration.model.DocumentRepairData.id;

/**
 * 已完成调拨的补空取证，原实际出库和入库事实同页批量读取并纳入预检摘要。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DocumentTransferHistorySourceService {
    private final RemoteWmsQueryService queryService;

    /**
     * 仅缺批次身份且存在完成下游的对象增加历史取证，写后仍使用原本地范围重新查询。
     *
     * @param task        同租户组织的任务
     * @param locals      原时点完整本地快照
     * @param allocations 按出库单隔离的实际分配
     * @return 包含完整正逆库存事实的原分配证据
     */
    public Map<Long, List<Map<String, Object>>> enrich(InventoryRepairTask task,
                                                       Map<Long, Map<String, List<Map<String, Object>>>> locals,
                                                       Map<Long, List<Map<String, Object>>> allocations) {
        Map<Long, List<Map<String, Object>>> result = new LinkedHashMap<>();
        allocations.forEach((billId, rows) -> result.put(billId, new ArrayList<>(rows)));
        // 1. 只为待补身份对象构造有界查询，正确跳过对象不增加整链远程装载。
        List<ActualShipmentQueryItemDto> shipments = new ArrayList<>();
        List<ActualReceiptQueryItemDto> receipts = new ArrayList<>();
        Map<String, Long> owners = new LinkedHashMap<>();
        for (Map.Entry<Long, Map<String, List<Map<String, Object>>>> entry : locals.entrySet()) {
            Map<String, List<Map<String, Object>>> local = entry.getValue();
            if (!needsHistory(local)) {
                continue;
            }
            addQueries(entry.getKey(), local, shipments, receipts, owners);
        }
        // 2. 正逆事实全部保留；空结果不能证明已完成，计划器继续阻塞。
        loadShipments(task, shipments, owners, result);
        loadReceipts(task, receipts, owners, result);
        log.debug("已完成调拨来源取证完成，taskId={}，shipmentItems={}，receiptItems={}",
                task.getId(), shipments.size(), receipts.size());
        return result;
    }

    private boolean needsHistory(Map<String, List<Map<String, Object>>> local) {
        return local.get("downstream").stream().anyMatch(row -> Objects.equals(id(row, "billStatus"), 3L))
                && (local.get("details").stream().anyMatch(row -> row.get("systemBatchNo") == null
                || row.get("systemBatchNo").toString().isBlank() || row.get("systemBatchType") == null)
                || local.getOrDefault("inboundDetails", List.of()).stream()
                .anyMatch(row -> row.get("systemBatchNo") == null || row.get("systemBatchNo").toString().isBlank()));
    }

    private void addQueries(Long billId, Map<String, List<Map<String, Object>>> local,
                            List<ActualShipmentQueryItemDto> shipments, List<ActualReceiptQueryItemDto> receipts,
                            Map<String, Long> owners) {
        BusinessBillInfoDto source = new BusinessBillInfoDto();
        source.setBusinessBillType(20);
        source.setBusinessBillId(billId);
        ExecutionBillInfoDto execution = new ExecutionBillInfoDto();
        execution.setExecutionBillType(20);
        execution.setExecutionBillId(billId);
        for (Map<String, Object> row : local.get("details")) {
            ActualShipmentQueryItemDto item = new ActualShipmentQueryItemDto();
            item.setRequestKey("S:" + billId + ":" + id(row, "id"));
            item.setSourceBill(source);
            item.setExecutionBill(execution);
            item.setExecutionBillProductId(id(row, "id"));
            item.setPdId(id(row, "pdId"));
            item.setSkuPdId(id(row, "skuPdId"));
            shipments.add(item);
            owners.put(item.getRequestKey(), billId);
        }
        for (Map<String, Object> row : local.getOrDefault("inboundDetails", List.of())) {
            InboundBillInfoDto bill = new InboundBillInfoDto();
            bill.setInboundBillType(21);
            bill.setInboundBillId(id(row, "orderId"));
            ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
            item.setRequestKey("R:" + billId + ":" + id(row, "id"));
            item.setInboundBill(bill);
            item.setInboundBillProductId(id(row, "id"));
            item.setPdId(id(row, "pdId"));
            item.setSkuPdId(id(row, "skuPdId"));
            receipts.add(item);
            owners.put(item.getRequestKey(), billId);
        }
    }

    private void loadShipments(InventoryRepairTask task, List<ActualShipmentQueryItemDto> items,
                               Map<String, Long> owners, Map<Long, List<Map<String, Object>>> result) {
        for (int start = 0; start < items.size(); start += 500) {
            ActualShipmentBatchQueryReqDto request = new ActualShipmentBatchQueryReqDto();
            request.setOrgId(task.getOrgId());
            request.setItems(items.subList(start, Math.min(start + 500, items.size())));
            Map<String, ActualShipmentQueryItemDto> requested = new LinkedHashMap<>();
            request.getItems().forEach(item -> requested.put(item.getRequestKey(), item));
            for (ActualShipmentRespDto fact : requireResult(queryService.actualShipmentBatchQuery(request))) {
                ActualShipmentQueryItemDto item = requested.get(fact.getRequestKey());
                if (item == null || !Boolean.TRUE.equals(fact.getFound())
                        || !Objects.equals(fact.getExecutionLineId(), item.getExecutionBillProductId())
                        || !Objects.equals(fact.getPdId(), item.getPdId()) || !Objects.equals(fact.getSkuPdId(), item.getSkuPdId())
                        || fact.getSourceBill() == null || !Objects.equals(fact.getSourceBill().getBusinessBillType(), 20)
                        || !Objects.equals(fact.getSourceBill().getBusinessBillId(), item.getSourceBill().getBusinessBillId())
                        || fact.getExecutionBill() == null || !Objects.equals(fact.getExecutionBill().getExecutionBillType(), 20)
                        || !Objects.equals(fact.getExecutionBill().getExecutionBillId(), item.getExecutionBill().getExecutionBillId())) {
                    throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
                }
                addFact(result.get(owners.get(fact.getRequestKey())), fact, "transferShipment");
            }
        }
    }

    private void loadReceipts(InventoryRepairTask task, List<ActualReceiptQueryItemDto> items,
                              Map<String, Long> owners, Map<Long, List<Map<String, Object>>> result) {
        for (int start = 0; start < items.size(); start += 500) {
            ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
            request.setOrgId(task.getOrgId());
            request.setItems(items.subList(start, Math.min(start + 500, items.size())));
            Map<String, ActualReceiptQueryItemDto> requested = new LinkedHashMap<>();
            request.getItems().forEach(item -> requested.put(item.getRequestKey(), item));
            for (ActualReceiptRespDto fact : requireResult(queryService.actualReceiptBatchQuery(request))) {
                ActualReceiptQueryItemDto item = requested.get(fact.getRequestKey());
                if (item == null || !Boolean.TRUE.equals(fact.getFound())
                        || !Objects.equals(fact.getExecutionLineId(), item.getInboundBillProductId())
                        || !Objects.equals(fact.getPdId(), item.getPdId()) || !Objects.equals(fact.getSkuPdId(), item.getSkuPdId())
                        || fact.getInboundBill() == null || !Objects.equals(fact.getInboundBill().getInboundBillType(), 21)
                        || !Objects.equals(fact.getInboundBill().getInboundBillId(), item.getInboundBill().getInboundBillId())
                        || fact.getExecutionBill() == null || !Objects.equals(fact.getExecutionBill().getExecutionBillType(), 21)
                        || !Objects.equals(fact.getExecutionBill().getExecutionBillId(), item.getInboundBill().getInboundBillId())) {
                    throw new IllegalStateException("REPAIR_REMOTE_SOURCE_IDENTITY_INVALID");
                }
                addFact(result.get(owners.get(fact.getRequestKey())), fact, "transferReceipt");
            }
        }
    }

    private void addFact(List<Map<String, Object>> result, Object fact, String kind) {
        Map<String, Object> row = new LinkedHashMap<>(JSON.parseObject(JSON.toJSONString(fact)));
        row.put("evidenceKind", kind);
        result.add(row);
    }

    private <T> List<T> requireResult(BaseResult<List<T>> result) {
        if (result == null || !result.isSuccess() || result.getData() == null
                || result.getData().stream().anyMatch(Objects::isNull)) {
            throw new IllegalStateException("REPAIR_REMOTE_SOURCE_RESPONSE_INVALID");
        }
        return result.getData();
    }
}
