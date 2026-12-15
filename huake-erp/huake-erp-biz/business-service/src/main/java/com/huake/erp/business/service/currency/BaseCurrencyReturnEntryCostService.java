package com.huake.erp.business.service.currency;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.service.inv.WmsInventoryCostSettlementService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.huake.erp.system.util.AmountUtil.divideSevenPlaces;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 本位币切换时按 WMS 实收事实回填退货和退料成本。
 *
 * @author 杨海生
 * @since 2026-10-21
 */
@Slf4j
@Service
public class BaseCurrencyReturnEntryCostService {

    private static final int RETURN_INBOUND_SETTLEMENT = 3;
    private static final int COMPLETED = 2;
    private static final String SELECTED_SETTLEMENT_SOURCE = "SELECTED_RETURN_SETTLEMENT";
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsInventoryCostSettlementService settlementService;

    /**
     * 批量读取本页退货实收及当前选用结转；无法精确对应的行留给执行器按汇率换算。
     *
     * @param batch 本位币切换批次
     * @param cfg 当前退货或退料表配置
     * @param rows 当前 keyset 页
     * @return 按行主键索引的可靠成本金额，缺少依据的行不返回
     */
    public Map<Long, Map<String, Object>> calculatePage(BizBaseCurrencySwitchBatch batch,
                                                        BaseCurrencyRecalcTable cfg,
                                                        List<Map<String, Object>> rows) {
        log.info("退货成本事实匹配开始，batchId={}，table={}，pageRows={}",
                batch.getId(), cfg.getTableName(), rows.size());
        // 1. 仅有成本回显且带 operationId 的行查询实收；缺 operationId 的行直接走原汇率分支。
        List<Map<String, Object>> candidates = rows.stream()
                .filter(row -> row.get("entry_cost") != null || row.get("entry_unit_price") != null)
                .toList();
        if (candidates.isEmpty()) {
            log.info("退货成本事实匹配完成，batchId={}，table={}，无需处理成本行", batch.getId(), cfg.getTableName());
            return Map.of();
        }
        List<Map<String, Object>> operationRows = candidates.stream()
                .filter(row -> CharSequenceUtil.isNotBlank((String) row.get("inbound_operation_id")))
                .toList();
        if (operationRows.isEmpty()) {
            logResult(batch, cfg, candidates.size(), 0);
            return Map.of();
        }

        // 2. 使用批次发起人及组织身份查询，冻结后的内部调用不能依赖在线登录凭证。
        if (!JHLongUtil.isNotNullOrZero(batch.getOperatorId())) {
            throw new IllegalStateException("BASE_CURRENCY_OPERATOR_MISSING:" + batch.getId());
        }
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            SecurityUserInfo user = SecurityUserInfo.build(batch.getTenantId(), batch.getOrgId(), batch.getOperatorId());
            user.setOriginalUser(SecurityUserInfo.build(batch.getTenantId(), batch.getOrgId(), batch.getOperatorId()));
            HuakeSecurityContextHolder.setContext(user);
            Map<Long, Map<String, Object>> result = calculateMatchedRows(batch, cfg, operationRows);
            logResult(batch, cfg, candidates.size(), result.size());
            return result;
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    private Map<Long, Map<String, Object>> calculateMatchedRows(BizBaseCurrencySwitchBatch batch,
                                                                BaseCurrencyRecalcTable cfg,
                                                                List<Map<String, Object>> rows) {
        ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
        request.setOrgId(batch.getOrgId());
        Map<String, Long> rowIdsByRequestKey = new HashMap<>(rows.size());
        Map<Long, String> operationIdsByRowId = new HashMap<>(rows.size());
        List<ActualReceiptQueryItemDto> items = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            Long rowId = toLong(row.get("row_id"));
            String operationId = (String) row.get("inbound_operation_id");
            String requestKey = cfg.getTableName() + ":" + rowId;
            ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
            item.setRequestKey(requestKey);
            item.setOperationId(operationId);
            item.setExecutionBillProductId(rowId);
            items.add(item);
            rowIdsByRequestKey.put(requestKey, rowId);
            operationIdsByRowId.put(rowId, operationId);
        }
        request.setItems(items);

        Map<Long, List<ActualReceiptRespDto>> factsByRowId = new HashMap<>();
        // 调用异常交给切换恢复流程；只有正常返回的空/不完整结果才按汇率降级。
        for (ActualReceiptRespDto fact : wmsInvRemoteQueryService.actualReceiptBatchQuery(request)) {
            Long rowId = rowIdsByRequestKey.get(fact.getRequestKey());
            if (rowId != null) {
                factsByRowId.computeIfAbsent(rowId, ignored -> new ArrayList<>()).add(fact);
            }
        }
        Set<String> settlementKeys = collectSettlementKeys(factsByRowId, operationIdsByRowId);
        if (settlementKeys.isEmpty()) {
            return Map.of();
        }
        Map<String, WmsInventoryCostSettlement> settlements = new HashMap<>();
        Set<String> duplicateSettlementKeys = new HashSet<>();
        List<WmsInventoryCostSettlement> selectedSettlements = settlementService.list(
                Wrappers.<WmsInventoryCostSettlement>lambdaQuery()
                        .eq(WmsInventoryCostSettlement::getTenantId, batch.getTenantId())
                        .eq(WmsInventoryCostSettlement::getOrgId, batch.getOrgId())
                        .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                        .eq(WmsInventoryCostSettlement::getSettlementType, RETURN_INBOUND_SETTLEMENT)
                        .eq(WmsInventoryCostSettlement::getStatus, COMPLETED)
                        .eq(WmsInventoryCostSettlement::getCurrentFlag, 1)
                        .eq(WmsInventoryCostSettlement::getSelectedFlag, 1)
                        .in(WmsInventoryCostSettlement::getSettlementOrderKey, settlementKeys));
        for (WmsInventoryCostSettlement settlement : selectedSettlements) {
            String key = settlement.getSettlementOrderKey();
            if (settlements.putIfAbsent(key, settlement) != null) {
                duplicateSettlementKeys.add(key);
            }
        }

        Map<Long, Map<String, Object>> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long rowId = toLong(row.get("row_id"));
            Map<String, Object> amounts = calculateRowAmounts(row, operationIdsByRowId.get(rowId),
                    factsByRowId.get(rowId), settlements, duplicateSettlementKeys);
            if (amounts != null) {
                result.put(rowId, amounts);
            }
        }
        return result;
    }

    private Set<String> collectSettlementKeys(Map<Long, List<ActualReceiptRespDto>> factsByRowId,
                                              Map<Long, String> operationIdsByRowId) {
        Set<String> keys = new HashSet<>();
        factsByRowId.forEach((rowId, facts) -> facts.forEach(fact -> {
            if (Objects.equals(fact.getOperationId(), operationIdsByRowId.get(rowId))
                    && Objects.equals(fact.getExecutionLineId(), rowId)
                    && Objects.equals(fact.getActionType(), RETURN_INBOUND_SETTLEMENT)
                    && CharSequenceUtil.isNotBlank(fact.getCostFactKey())) {
                keys.add(fact.getOperationId() + ":" + fact.getCostFactKey());
            }
        }));
        return keys;
    }

    private Map<String, Object> calculateRowAmounts(Map<String, Object> row,
                                                    String operationId,
                                                    List<ActualReceiptRespDto> facts,
                                                    Map<String, WmsInventoryCostSettlement> settlements,
                                                    Set<String> duplicateSettlementKeys) {
        if (facts == null || facts.isEmpty() || operationId == null) {
            return null;
        }
        BigDecimal totalQuantity = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        LocalDateTime earliestEffectiveAt = null;
        Set<String> costFactKeys = new HashSet<>();
        for (ActualReceiptRespDto fact : facts) {
            if (!Boolean.TRUE.equals(fact.getFound())
                    || !Objects.equals(fact.getOperationId(), operationId)
                    || !Objects.equals(fact.getExecutionLineId(), toLong(row.get("row_id")))
                    || !Objects.equals(fact.getActionType(), RETURN_INBOUND_SETTLEMENT)
                    || CharSequenceUtil.isBlank(fact.getCostFactKey())
                    || fact.getQuantity() == null || fact.getQuantity().signum() <= 0
                    || fact.getEffectiveAt() == null || !costFactKeys.add(fact.getCostFactKey())) {
                return null;
            }
            String key = operationId + ":" + fact.getCostFactKey();
            WmsInventoryCostSettlement settlement = settlements.get(key);
            if (settlement == null || duplicateSettlementKeys.contains(key)
                    || settlement.getInventoryCostAmount() == null) {
                return null;
            }
            totalQuantity = totalQuantity.add(fact.getQuantity());
            totalCost = totalCost.add(settlement.getInventoryCostAmount());
            if (earliestEffectiveAt == null || fact.getEffectiveAt().isBefore(earliestEffectiveAt)) {
                earliestEffectiveAt = fact.getEffectiveAt();
            }
        }
        // 不采用部分结转金额，确保只有完整事实才能覆盖成本回显。
        BigDecimal expectedQuantity = toBigDecimal(row.get("return_quantity"));
        if (totalQuantity.signum() <= 0 || expectedQuantity == null
                || totalQuantity.compareTo(expectedQuantity) != 0 || earliestEffectiveAt == null) {
            return null;
        }
        Map<String, Object> result = new HashMap<>(3);
        result.put("entry_cost", settingAmountFormat(totalCost));
        result.put("entry_unit_price", settingAmountFormat(divideSevenPlaces(totalCost, totalQuantity)));
        result.put("biz_date", Date.from(earliestEffectiveAt.atZone(BUSINESS_ZONE).toInstant()));
        result.put("rate_used", SELECTED_SETTLEMENT_SOURCE);
        return result;
    }

    private void logResult(BizBaseCurrencySwitchBatch batch, BaseCurrencyRecalcTable cfg,
                           int candidateRows, int matchedRows) {
        int fallbackRows = candidateRows - matchedRows;
        log.info("退货成本事实匹配完成，batchId={}，table={}，matchedRows={}，fallbackRows={}",
                batch.getId(), cfg.getTableName(), matchedRows, fallbackRows);
        if (fallbackRows > 0) {
            log.warn("退货成本事实未完整匹配，按交叉汇率换算，batchId={}，table={}，fallbackRows={}",
                    batch.getId(), cfg.getTableName(), fallbackRows);
        }
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value == null ? null : Long.valueOf(value.toString());
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        return value == null ? null : new BigDecimal(value.toString());
    }
}
