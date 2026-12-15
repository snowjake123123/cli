package com.huake.erp.business.service.currency;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.dao.BaseCurrencyRecalcMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchAmountLog;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 本位币切换的可执行成本快照换算及关联口径校验。
 *
 * @author 杨海生
 * @since 2026-10-20
 */
@Slf4j
@Service
public class BaseCurrencyCostPayloadService {

    private static final Set<String> ROOT_KEYS = Set.of("movementId", "movementDetailId", "layerChanges",
            "businessSourceType", "businessSubType", "originalFifoSettlementId", "originalMwamSettlementId",
            "fifoAmount", "mwamAmount", "crossWarehouse", "sourceLayerRestores", "undoRestoration",
            "ownershipChangeKey", "targetCostScopeType", "quantity", "amount", "migration", "fifoLayers",
            "costDifferenceReason", "sourceTable", "sourcePrimaryKey", "modifiedBy", "modifiedAt", "tenantId", "orgId",
            "scopeTransferred", "scopeTransfer", "layerTransfers", "sourceCostScopeType", "sourceRelatedOrderType",
            "sourceRelatedOrderId", "sourceRelatedOrderLineId");
    private static final Set<String> CHANGE_KEYS = Set.of("layerId", "oldQuantity", "newQuantity", "oldAmount",
            "newAmount", "oldStatus", "newStatus", "oldVersion");

    @Resource
    private BaseCurrencyRecalcMapper recalcMapper;
    @Resource
    private SysExchangeRateService exchangeRateService;

    /**
     * 按来源层日期换算 FIFO 快照，并由层增减额重建结转金额；业务金额仍用结转日期。
     *
     * @param batch 切换批次
     * @param rows 本页结转及原 JSON
     * @param rateCache 批次汇率缓存
     * @return 结转 ID 到目标 JSON、库存成本及成本差异金额
     */
    public Map<Long, Map<String, Object>> convertPage(BizBaseCurrencySwitchBatch batch, List<Map<String, Object>> rows,
                                                        Map<String, CrossRateDetail> rateCache) {
        log.info("成本快照换算开始，batchId = {}, rows = {}", batch.getId(), rows.size());
        // 1. 批量加载关联日期，不在逐行解析中访问数据库。
        Map<Long, Set<Long>> layerReferences = new HashMap<>();
        Map<Long, Set<Long>> settlementReferences = new HashMap<>();
        Map<Long, JSONObject> payloads = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("row_id")).longValue();
            Object value = row.get("result_payload");
            if (value == null) {
                int type = ((Number) row.get("settlement_type")).intValue();
                if (type == 1 || type == 3 || type == 4 || type == 5 || type == 6) {
                    throw new IllegalStateException("COST_PAYLOAD_MISSING:" + id);
                }
                continue;
            }
            JSONObject payload = JSON.parseObject(value.toString());
            if (payload == null || !ROOT_KEYS.containsAll(payload.keySet())) {
                throw new IllegalStateException("COST_PAYLOAD_SCHEMA_UNSUPPORTED:" + id);
            }
            payloads.put(id, payload);
            Set<Long> layers = new HashSet<>();
            collectIds(payload, "layerChanges", "layerId", layers);
            collectIds(payload, "sourceLayerRestores", "layerId", layers);
            collectIds(payload, "layerTransfers", "sourceLayerId", layers);
            collectIds(payload, "layerTransfers", "publicLayerId", layers);
            layerReferences.put(id, layers);
            Set<Long> settlements = new HashSet<>();
            collectIds(payload, "fifoLayers", "layerSettlementId", settlements);
            addId(payload.getLong("originalFifoSettlementId"), settlements);
            addId(payload.getLong("originalMwamSettlementId"), settlements);
            Object originalId = row.get("original_settlement_id");
            if (originalId instanceof Number number) {
                addId(number.longValue(), settlements);
            }
            settlementReferences.put(id, settlements);
        }
        Map<Long, BigDecimal> layerRates = referenceRates(batch, "wms_inventory_cost_layer", layerReferences, rateCache);
        Map<Long, Map<String, Object>> originalSettlements = referenceRows(batch, "wms_inventory_cost_settlement",
                settlementReferences);
        Map<Long, BigDecimal> settlementRates = new HashMap<>();
        originalSettlements.forEach((id, row) -> settlementRates.put(id, rate(batch, (Date) row.get("biz_date"), rateCache)));
        Map<Long, Map<String, Object>> undoResults = undoRestorations(
                batch, rows, payloads, originalSettlements, settlementRates, rateCache);
        // 2. 只换明确的金额字段，ID、数量、版本与 Saga 请求摘要均不变。
        Map<Long, Map<String, Object>> results = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("row_id")).longValue();
            JSONObject payload = payloads.get(id);
            if (payload == null) {
                continue;
            }
            BigDecimal rate = rate(batch, (Date) row.get("biz_date"), rateCache);
            BigDecimal inventoryRate = restorationRate(row, payload, originalSettlements, settlementRates, rate);
            // 先核对旧币快照，来源链换算不能掩盖已有金额不平。
            verifyAmount(row, payload, new BigDecimal(row.get("inventory_cost_amount").toString()));
            convertFields(payload, rate, List.of("amount", "mwamAmount"));
            convertReferencedArray(payload, "layerChanges", layerRates);
            convertReferencedArray(payload, "sourceLayerRestores", layerRates);
            convertReferencedArray(payload, "fifoLayers", settlementRates);
            convertReferencedArray(payload, "layerTransfers", layerRates);
            Long mwamId = payload.getLong("originalMwamSettlementId");
            if (JHLongUtil.isNotNullOrZero(mwamId) && payload.containsKey("mwamAmount")) {
                JSONObject original = JSON.parseObject(row.get("result_payload").toString());
                payload.put("mwamAmount", convert(original.getBigDecimal("mwamAmount"), referenceRate(mwamId, settlementRates)));
            }
            BigDecimal fifoAmount = fifoAmount(row, payload);
            boolean special = ((Number) row.get("cost_scope_type")).intValue() == 1;
            if (special) {
                // 专项双账按均价估值；层按比例扣减仅用于余额追溯，不能拿层差额覆盖结转成本。
                Long fifoId = payload.getLong("originalFifoSettlementId");
                convertFields(payload, JHLongUtil.isNotNullOrZero(fifoId)
                        ? referenceRate(fifoId, settlementRates) : inventoryRate, List.of("fifoAmount"));
            } else if (fifoAmount != null && payload.containsKey("fifoAmount")) {
                payload.put("fifoAmount", fifoAmount);
            } else {
                convertFields(payload, rate, List.of("fifoAmount"));
            }
            BigDecimal inventoryAmount = convert(new BigDecimal(row.get("inventory_cost_amount").toString()), inventoryRate);
            if (((Number) row.get("cost_method")).intValue() == 1 && special && payload.containsKey("fifoAmount")) {
                inventoryAmount = payload.getBigDecimal("fifoAmount");
            } else if (((Number) row.get("cost_method")).intValue() == 1 && !special && fifoAmount != null) {
                inventoryAmount = fifoAmount;
            } else if (((Number) row.get("cost_method")).intValue() == 0 && payload.containsKey("mwamAmount")) {
                inventoryAmount = payload.getBigDecimal("mwamAmount");
            }
            if (Boolean.TRUE.equals(payload.getBoolean("undoRestoration"))) {
                Long originalId = ((Number) row.get("original_settlement_id")).longValue();
                BigDecimal ratio = new BigDecimal(row.get("quantity").toString()).divide(
                        new BigDecimal(originalSettlements.get(originalId).get("quantity").toString()), 6, RoundingMode.HALF_UP);
                inventoryAmount = convert(new BigDecimal(undoResults.get(originalId).get("inventory_cost_amount").toString()), ratio);
            }
            if (payload.containsKey("amount")) {
                payload.put("amount", inventoryAmount);
            }
            verifyAmount(row, payload, inventoryAmount);
            Map<String, Object> result = new HashMap<>();
            result.put("result_payload", payload.toJSONString());
            result.put("inventory_cost_amount", inventoryAmount);
            Object businessAmount = row.get("original_business_amount");
            result.put("cost_variance_amount", businessAmount == null ? null
                    : inventoryAmount.subtract(convert(new BigDecimal(businessAmount.toString()), rate)));
            results.put(id, result);
        }
        log.info("成本快照换算校验完成，batchId = {}, rows = {}", batch.getId(), results.size());
        return results;
    }

    /**
     * 按已持久化流水主键顺序累计 MWAM 余额，转出沿来源池估值，末笔承接余额。
     *
     * @param batch 当前切换批次
     * @param rows 本页未换算的成本流水
     * @param results 已按来源层换算的本页结果，在本方法中同步金额及 JSON
     * @param rateCache 批次汇率缓存
     * @param balances 本次表重算的跨页余额及原结转估值，不在服务实例间共享
     */
    public void restateMwamPage(BizBaseCurrencySwitchBatch batch, List<Map<String, Object>> rows,
                                Map<Long, Map<String, Object>> results, Map<String, CrossRateDetail> rateCache,
                                Map<String, BaseCurrencyCostBalance> balances) {
        log.info("均价成本余额重述开始，batchId = {}, rows = {}", batch.getId(), rows.size());
        // 1. 读取原币成本及已换算结果，历史版本仅保留明确引用所需的估值。
        for (Map<String, Object> row : rows) {
            Long id = ((Number) row.get("row_id")).longValue();
            boolean mwam = ((Number) row.get("cost_method")).intValue() == 0;
            Map<String, Object> result = results.get(id);
            JSONObject original = row.get("result_payload") == null ? new JSONObject()
                    : JSON.parseObject(row.get("result_payload").toString());
            BigDecimal oldAmount = mwam ? new BigDecimal(row.get("inventory_cost_amount").toString())
                    : original.getBigDecimal("mwamAmount");
            if (oldAmount == null || ((Number) row.get("status")).intValue() != 2) {
                continue;
            }
            BigDecimal converted = mwam && result != null
                    ? (BigDecimal) result.get("inventory_cost_amount")
                    : convert(oldAmount, rate(batch, (Date) row.get("biz_date"), rateCache));
            if (((Number) row.get("current_flag")).intValue() != 1) {
                // 历史版本仍可作为明确引用的估值依据，但不得计入当前库存余额。
                if (mwam) {
                    balances.put("S:" + id, new BaseCurrencyCostBalance(oldAmount, converted,
                            new BigDecimal(row.get("quantity").toString())));
                }
                continue;
            }
            // 2. 先计算来源成本，再同步快照并推进单账余额；同页与跨页使用同一累计口径。
            BigDecimal target = mwamTarget(row, original, oldAmount, converted, balances);
            // FIFO 双账快照中的 mwamAmount 同步预估；仅 MWAM 本行推进余额，不能双重记账。
            updateMwamResult(result, target, mwam);
            if (mwam) {
                advanceMwamBalances(row, original, oldAmount, target, balances);
            }
        }
        log.info("均价成本余额重述完成，batchId = {}, rows = {}", batch.getId(), rows.size());
    }

    /**
     * 退货及冲销沿原结转分配，普通出库及转移沿旧余额占比分配；整笔清空直接取目标余额。
     */
    private BigDecimal mwamTarget(Map<String, Object> row, JSONObject payload, BigDecimal oldAmount,
                                  BigDecimal converted, Map<String, BaseCurrencyCostBalance> balances) {
        int type = ((Number) row.get("settlement_type")).intValue();
        BigDecimal quantity = new BigDecimal(row.get("quantity").toString());
        if (oldAmount.signum() < 0 || quantity.signum() <= 0 || type < 0 || type > 6) {
            throw new IllegalStateException("COST_MWAM_AMOUNT_INVALID:" + row.get("row_id"));
        }
        Long originalId = mwamOriginalId(row, payload);
        if ((type == 3 || type == 5 || Boolean.TRUE.equals(payload.getBoolean("undoRestoration")))
                && JHLongUtil.isNotNullOrZero(originalId)) {
            BaseCurrencyCostBalance source = balances.get("S:" + originalId);
            if (source == null) {
                throw new IllegalStateException("COST_MWAM_SOURCE_MISSING:" + row.get("row_id"));
            }
            BaseCurrencyCostBalance used = balance(balances, "R:" + type + ":" + originalId);
            BigDecimal cumulative = used.oldAmount().add(oldAmount);
            if (cumulative.compareTo(source.oldAmount()) > 0
                    || used.quantity().add(quantity).compareTo(source.quantity()) > 0) {
                throw new IllegalStateException("COST_MWAM_SOURCE_EXCEEDED:" + row.get("row_id"));
            }
            return allocateCost(source, cumulative).subtract(used.targetAmount());
        }
        if (type == 0 || type == 3 || type == 5) {
            return converted;
        }
        BaseCurrencyCostBalance source = balance(balances, mwamPoolKey(row, false));
        if (oldAmount.compareTo(source.oldAmount()) > 0 || quantity.compareTo(source.quantity()) > 0) {
            throw new IllegalStateException("COST_MWAM_POOL_EXCEEDED:" + row.get("row_id"));
        }
        return allocateCost(source, oldAmount);
    }

    /**
     * 按旧金额占比分配目标金额，完整消耗承接全部剩余额，零成本不产生虚构金额。
     */
    private BigDecimal allocateCost(BaseCurrencyCostBalance source, BigDecimal amount) {
        if (amount.compareTo(source.oldAmount()) == 0) {
            return source.targetAmount();
        }
        return source.oldAmount().signum() == 0 ? BigDecimal.ZERO
                : amount.multiply(source.targetAmount()).divide(source.oldAmount(), 6, RoundingMode.HALF_UP);
    }

    private Long mwamOriginalId(Map<String, Object> row, JSONObject payload) {
        return ((Number) row.get("cost_method")).intValue() == 0
                ? ((Number) row.get("original_settlement_id")).longValue() : payload.getLong("originalMwamSettlementId");
    }

    /**
     * 金额、差异与已有顶层金额快照同批写入；层映射仍保持 FIFO 的来源层口径。
     */
    private void updateMwamResult(Map<String, Object> result, BigDecimal amount, boolean mwam) {
        if (result == null) {
            return;
        }
        JSONObject payload = JSON.parseObject(result.get("result_payload").toString());
        if (payload.containsKey("mwamAmount")) {
            payload.put("mwamAmount", amount);
        }
        if (mwam) {
            BigDecimal previous = (BigDecimal) result.get("inventory_cost_amount");
            if (payload.containsKey("amount")) {
                payload.put("amount", amount);
            }
            result.put("inventory_cost_amount", amount);
            if (result.get("cost_variance_amount") instanceof BigDecimal variance) {
                result.put("cost_variance_amount", variance.add(amount.subtract(previous)));
            }
        }
        result.put("result_payload", payload.toJSONString());
    }

    /**
     * 仅推进当前有效 MWAM 单账；归属转移同时对倒来源与公共池，不修改数量或操作号。
     */
    private void advanceMwamBalances(Map<String, Object> row, JSONObject payload, BigDecimal oldAmount,
                                      BigDecimal target, Map<String, BaseCurrencyCostBalance> balances) {
        int type = ((Number) row.get("settlement_type")).intValue();
        BigDecimal quantity = new BigDecimal(row.get("quantity").toString());
        Long originalId = mwamOriginalId(row, payload);
        if ((type == 3 || type == 5 || Boolean.TRUE.equals(payload.getBoolean("undoRestoration")))
                && JHLongUtil.isNotNullOrZero(originalId)) {
            addBalance(balances, "R:" + type + ":" + originalId, oldAmount, target, quantity);
        }
        int sign = type == 0 || type == 3 || type == 5 ? 1 : -1;
        addBalance(balances, mwamPoolKey(row, false), oldAmount.multiply(BigDecimal.valueOf(sign)),
                target.multiply(BigDecimal.valueOf(sign)), quantity.multiply(BigDecimal.valueOf(sign)));
        if (type == 6) {
            if (!Integer.valueOf(0).equals(payload.getInteger("targetCostScopeType"))) {
                throw new IllegalStateException("COST_MWAM_TRANSFER_TARGET_INVALID:" + row.get("row_id"));
            }
            addBalance(balances, mwamPoolKey(row, true), oldAmount, target, quantity);
        }
        balances.put("S:" + row.get("row_id"), new BaseCurrencyCostBalance(oldAmount, target, quantity));
    }

    private String mwamPoolKey(Map<String, Object> row, boolean publicTarget) {
        return "P:" + row.get("pd_id") + ":" + row.get("sku_pd_id") + ":" + row.get("warehouse_type")
                + (publicTarget ? ":0:0:0:0" : ":" + row.get("cost_scope_type") + ":" + row.get("related_order_type")
                + ":" + row.get("related_order_id") + ":" + row.get("related_order_line_id"));
    }

    private BaseCurrencyCostBalance balance(Map<String, BaseCurrencyCostBalance> balances, String key) {
        return balances.getOrDefault(key, new BaseCurrencyCostBalance(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    /**
     * 严格校验逐步余额守恒，不以容差或截零掩盖金额、数量不一致。
     */
    private void addBalance(Map<String, BaseCurrencyCostBalance> balances, String key, BigDecimal oldAmount,
                             BigDecimal target, BigDecimal quantity) {
        BaseCurrencyCostBalance previous = balance(balances, key);
        BaseCurrencyCostBalance next = new BaseCurrencyCostBalance(previous.oldAmount().add(oldAmount),
                previous.targetAmount().add(target), previous.quantity().add(quantity));
        if (next.oldAmount().signum() < 0 || next.targetAmount().signum() < 0 || next.quantity().signum() < 0
                || (next.quantity().signum() == 0 && (next.oldAmount().signum() != 0 || next.targetAmount().signum() != 0))) {
            throw new IllegalStateException("COST_MWAM_BALANCE_INVALID:" + key);
        }
        balances.put(key, next);
    }

    /**
     * 先重述被冲销的原还原成本，保证跨日与跨分页冲销均抵销原成本，不生成虚构层版本。
     */
    private Map<Long, Map<String, Object>> undoRestorations(BizBaseCurrencySwitchBatch batch,
            List<Map<String, Object>> rows, Map<Long, JSONObject> payloads, Map<Long, Map<String, Object>> originals,
            Map<Long, BigDecimal> settlementRates, Map<String, CrossRateDetail> rateCache) {
        Set<Long> originalIds = new HashSet<>();
        for (Map<String, Object> row : rows) {
            JSONObject payload = payloads.get(((Number) row.get("row_id")).longValue());
            if (payload != null && Boolean.TRUE.equals(payload.getBoolean("undoRestoration"))) {
                restorationRate(row, payload, originals, settlementRates, BigDecimal.ONE);
                originalIds.add(((Number) row.get("original_settlement_id")).longValue());
            }
        }
        if (originalIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Map<String, Object>> snapshots = new HashMap<>();
        originalIds.forEach(id -> {
            Map<String, Object> snapshot = new HashMap<>(originals.get(id));
            snapshot.remove("original_business_amount");
            snapshots.put(id, snapshot);
        });
        List<Map<String, Object>> logs = recalcMapper.selectCostSettlementOriginalLogs(batch, new ArrayList<>(originalIds));
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> item : logs) {
            Long id = ((Number) item.get("row_id")).longValue();
            String column = item.get("column_name").toString();
            Object value = item.get("result_payload".equals(column) ? "old_payload" : "old_amount");
            if (!snapshots.containsKey(id) || value == null || !seen.add(id + ":" + column)) {
                throw new IllegalStateException("COST_PAYLOAD_REFERENCE_SNAPSHOT_INVALID:" + id);
            }
            snapshots.get(id).put(column, value);
        }
        for (Long id : originalIds) {
            if (seen.contains(id + ":inventory_cost_amount") != seen.contains(id + ":result_payload")) {
                throw new IllegalStateException("COST_PAYLOAD_REFERENCE_SNAPSHOT_INVALID:" + id);
            }
        }
        return convertPage(batch, new ArrayList<>(snapshots.values()), rateCache);
    }

    /**
     * 专项转公共及退货还原冲销沿原结转估值，不能改用后续转移或冲销日期重新估值。
     */
    private BigDecimal restorationRate(Map<String, Object> row, JSONObject payload,
                                       Map<Long, Map<String, Object>> originals,
                                       Map<Long, BigDecimal> settlementRates, BigDecimal fallback) {
        boolean transfer = Boolean.TRUE.equals(payload.getBoolean("scopeTransfer"));
        boolean undo = Boolean.TRUE.equals(payload.getBoolean("undoRestoration"));
        if (!transfer && !undo) {
            return fallback;
        }
        int type = ((Number) row.get("settlement_type")).intValue();
        Object originalId = row.get("original_settlement_id");
        if ((transfer && (type != 6 || payload.getJSONArray("layerTransfers") == null
                || payload.getJSONArray("layerTransfers").isEmpty())) || (undo && type != 4)
                || !(originalId instanceof Number number) || !JHLongUtil.isNotNullOrZero(number.longValue())
                || number.longValue() < 0) {
            throw new IllegalStateException("COST_PAYLOAD_REFERENCE_MISSING:" + row.get("row_id"));
        }
        Map<String, Object> original = originals.get(number.longValue());
        if (original == null || ((Number) original.get("settlement_type")).intValue() != (undo ? 3 : 1)
                || !Objects.equals(original.get("cost_method"), row.get("cost_method"))
                || new BigDecimal(original.get("quantity").toString()).signum() <= 0
                || new BigDecimal(row.get("quantity").toString()).signum() <= 0
                || new BigDecimal(row.get("quantity").toString()).compareTo(
                        new BigDecimal(original.get("quantity").toString())) > 0) {
            throw new IllegalStateException("COST_PAYLOAD_REFERENCE_INVALID:" + row.get("row_id"));
        }
        return referenceRate(number.longValue(), settlementRates);
    }

    /**
     * JSON 批量写入后全量读回，校验组织范围、缺行及 JSON 语义，兼容 MySQL JSON 规范化。
     *
     * @param batch 切换批次
     * @param updates 行 ID 和目标 JSON
     */
    public void verifyPersisted(BizBaseCurrencySwitchBatch batch, List<Map<String, Object>> updates) {
        if (updates == null || updates.isEmpty()) {
            return;
        }
        log.debug("成本快照读回核对开始，batchId = {}, rows = {}", batch.getId(), updates.size());
        List<Long> ids = updates.stream().map(row -> ((Number) row.get("rowId")).longValue()).toList();
        BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName("wms_inventory_cost_settlement");
        Map<Long, Object> current = new HashMap<>();
        recalcMapper.selectRowsByIds(cfg, batch.getOrgId(), batch.getTenantId(), ids)
                .forEach(row -> current.put(((Number) row.get("row_id")).longValue(), row.get("result_payload")));
        for (Map<String, Object> update : updates) {
            Long id = ((Number) update.get("rowId")).longValue();
            Object actual = current.get(id);
            Object expected = update.get("value");
            if (!current.containsKey(id) || !jsonEquals(
                    actual == null ? null : JSON.parse(actual.toString()),
                    expected == null ? null : JSON.parse(expected.toString()))) {
                throw new IllegalStateException("COST_PAYLOAD_PERSIST_MISMATCH:" + id);
            }
        }
    }

    /**
     * 恢复前核实每个已换算结转均有原 JSON；历史批次缺快照时保持冻结，禁止反乘汇率猜值。
     *
     * @param batch 待恢复批次
     * @param logs 批次全部审计
     */
    public void verifyRecoverySnapshots(BizBaseCurrencySwitchBatch batch, List<BizBaseCurrencySwitchAmountLog> logs) {
        log.info("成本快照恢复依据核对开始，batchId = {}", batch.getId());
        // 1. 从本批审计收集结转与原 JSON，拒绝重复或不完整快照。
        Set<Long> settlementIds = new HashSet<>();
        Map<Long, BizBaseCurrencySwitchAmountLog> snapshots = new HashMap<>();
        for (BizBaseCurrencySwitchAmountLog item : logs) {
            if (!"wms_inventory_cost_settlement".equals(item.getTableName())) {
                continue;
            }
            settlementIds.add(item.getRowId());
            if ("result_payload".equals(item.getColumnName())) {
                if (item.getOldPayload() == null || item.getNewPayload() == null
                        || snapshots.put(item.getRowId(), item) != null) {
                    throw new IllegalStateException("RECOVERY_COST_PAYLOAD_SNAPSHOT_INVALID:" + item.getRowId());
                }
            }
        }
        // 2. 按 500 行批量核对真实组织记录；历史批次缺原文时保持冻结。
        List<Long> ids = new ArrayList<>(settlementIds);
        BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName("wms_inventory_cost_settlement");
        for (int i = 0; i < ids.size(); i += 500) {
            List<Long> page = ids.subList(i, Math.min(i + 500, ids.size()));
            List<Map<String, Object>> rows = recalcMapper.selectRowsByIds(cfg, batch.getOrgId(), batch.getTenantId(), page);
            if (rows.size() != page.size()) {
                throw new IllegalStateException("RECOVERY_COST_SETTLEMENT_MISSING:" + batch.getId());
            }
            for (Map<String, Object> row : rows) {
                Long id = ((Number) row.get("row_id")).longValue();
                if (row.get("result_payload") != null && !snapshots.containsKey(id)) {
                    throw new IllegalStateException("RECOVERY_COST_PAYLOAD_SNAPSHOT_MISSING:" + id);
                }
            }
        }
    }

    /**
     * 按原出库 keyset 分页核对历史还原预算，覆盖同仓、跨仓混合及分笔换币舍入。
     *
     * @param batch 已完成金额与 JSON 重算的切换批次
     */
    public void verifyRestorationBudgets(BizBaseCurrencySwitchBatch batch) {
        log.info("成本历史还原预算核对开始，batchId = {}", batch.getId());
        BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTable.table("wms_inventory_cost_settlement", "id",
                        "inventory_cost_amount").date("t.inventory_effective_at")
                .rowFilter("t.settlement_type = 1 AND t.current_flag = 1 AND t.cost_result_version = 0");
        Long lastId = null;
        while (true) {
            // 1. 每页只加载 500 个原出库及对应历史还原，不全量加载组织历史快照。
            List<Map<String, Object>> originals = recalcMapper.selectRecalcPage(
                    cfg, batch, lastId, null, 500);
            if (originals.isEmpty()) {
                break;
            }
            List<Long> ids = originals.stream().map(row -> ((Number) row.get("row_id")).longValue()).toList();
            Map<Long, List<Map<String, Object>>> restorations = recalcMapper
                    .selectCostRestorationsByOriginalIds(batch.getOrgId(), ids).stream()
                    .collect(Collectors.groupingBy(row -> ((Number) row.get("original_settlement_id")).longValue()));
            // 2. 沿用编排按还原类型分别累计的口径，FIFO 另外核对各源层预算。
            for (Map<String, Object> original : originals) {
                Long id = ((Number) original.get("row_id")).longValue();
                Map<Integer, List<Map<String, Object>>> byType = restorations.getOrDefault(id, List.of()).stream()
                        .collect(Collectors.groupingBy(row -> ((Number) row.get("settlement_type")).intValue()));
                byType.values().forEach(history -> verifyOriginalBudget(original, history));
            }
            lastId = ids.get(ids.size() - 1);
        }
        log.info("成本历史还原预算核对完成，batchId = {}", batch.getId());
    }

    private void verifyOriginalBudget(Map<String, Object> original, List<Map<String, Object>> history) {
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        Map<String, Map<String, BigDecimal>> restoredLayers = new HashMap<>();
        boolean fifo = ((Number) original.get("cost_method")).intValue() == 1;
        for (Map<String, Object> restored : history) {
            quantity = quantity.add(new BigDecimal(restored.get("quantity").toString()));
            amount = amount.add(new BigDecimal(restored.get("inventory_cost_amount").toString()));
            if (fifo) {
                layerBudgets(JSON.parseObject(restored.get("result_payload").toString()), false)
                        .forEach((id, values) -> mergeBudget(restoredLayers, id, values.get("quantity"), values.get("amount")));
            }
        }
        try {
            verifyBudget(new BigDecimal(original.get("quantity").toString()),
                    new BigDecimal(original.get("inventory_cost_amount").toString()), quantity, amount);
        } catch (IllegalStateException error) {
            throw new IllegalStateException("COST_PAYLOAD_RESTORATION_BUDGET_MISMATCH:" + original.get("row_id"), error);
        }
        if (fifo) {
            Map<String, Map<String, BigDecimal>> available = layerBudgets(
                    JSON.parseObject(original.get("result_payload").toString()), true);
            restoredLayers.forEach((id, values) -> {
                Map<String, BigDecimal> budget = available.get(id);
                if (budget == null) {
                    throw new IllegalStateException("COST_PAYLOAD_SOURCE_LAYER_MISSING:" + original.get("row_id") + ":" + id);
                }
                verifyBudget(budget.get("quantity"), budget.get("amount"), values.get("quantity"), values.get("amount"));
            });
        }
    }

    private Map<String, Map<String, BigDecimal>> layerBudgets(JSONObject payload, boolean outbound) {
        Map<String, Map<String, BigDecimal>> budgets = new HashMap<>();
        boolean cross = Boolean.TRUE.equals(payload.getBoolean("crossWarehouse"));
        String key = cross ? "sourceLayerRestores" : payload.containsKey("layerChanges") ? "layerChanges" : "fifoLayers";
        JSONArray array = payload.getJSONArray(key);
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                JSONObject item = array.getJSONObject(i);
                boolean change = "layerChanges".equals(key);
                BigDecimal quantity = change
                        ? item.getBigDecimal("newQuantity").subtract(item.getBigDecimal("oldQuantity"))
                        : item.getBigDecimal("quantity");
                BigDecimal amount = change ? item.getBigDecimal("newAmount").subtract(item.getBigDecimal("oldAmount"))
                        : item.getBigDecimal("amount");
                String id = "fifoLayers".equals(key) ? "S:" + item.getLong("layerSettlementId") : "L:" + item.getLong("layerId");
                mergeBudget(budgets, id, change && outbound ? quantity.negate() : quantity,
                        change && outbound ? amount.negate() : amount);
            }
        }
        return budgets;
    }

    private void mergeBudget(Map<String, Map<String, BigDecimal>> budgets, String id,
                              BigDecimal quantity, BigDecimal amount) {
        Map<String, BigDecimal> values = budgets.computeIfAbsent(id, key -> new HashMap<>());
        values.merge("quantity", quantity, BigDecimal::add);
        values.merge("amount", amount, BigDecimal::add);
    }

    private void verifyBudget(BigDecimal availableQty, BigDecimal availableAmount,
                               BigDecimal restoredQty, BigDecimal restoredAmount) {
        if (restoredQty.signum() < 0 || restoredAmount.signum() < 0
                || restoredQty.compareTo(availableQty) > 0 || restoredAmount.compareTo(availableAmount) > 0
                || (restoredQty.compareTo(availableQty) == 0 && restoredAmount.compareTo(availableAmount) != 0)) {
            throw new IllegalStateException("COST_PAYLOAD_RESTORATION_BUDGET_MISMATCH");
        }
    }

    /**
     * MySQL JSON 会规范化数字格式，金额按十进制比较，不能因 10.0 与 10.000000 误报。
     */
    private boolean jsonEquals(Object left, Object right) {
        if (left instanceof Number && right instanceof Number) {
            return new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString())) == 0;
        }
        if (left instanceof JSONObject l && right instanceof JSONObject r) {
            return l.keySet().equals(r.keySet()) && l.keySet().stream().allMatch(key -> jsonEquals(l.get(key), r.get(key)));
        }
        if (left instanceof JSONArray l && right instanceof JSONArray r) {
            if (l.size() != r.size()) {
                return false;
            }
            for (int i = 0; i < l.size(); i++) {
                if (!jsonEquals(l.get(i), r.get(i))) {
                    return false;
                }
            }
            return true;
        }
        return Objects.equals(left, right);
    }

    private Map<Long, BigDecimal> referenceRates(BizBaseCurrencySwitchBatch batch, String table,
                                                 Map<Long, Set<Long>> references,
                                                 Map<String, CrossRateDetail> rateCache) {
        Map<Long, BigDecimal> rates = new HashMap<>();
        referenceRows(batch, table, references).forEach((id, row) ->
                rates.put(id, rate(batch, (Date) row.get("biz_date"), rateCache)));
        return rates;
    }

    /**
     * 批量加载真实关联行，金额换算与冲销依据校验复用同一组织范围。
     */
    private Map<Long, Map<String, Object>> referenceRows(BizBaseCurrencySwitchBatch batch, String table,
                                                        Map<Long, Set<Long>> references) {
        List<Long> ids = references.values().stream().flatMap(Set::stream).distinct().toList();
        Map<Long, Map<String, Object>> rows = new HashMap<>();
        if (!ids.isEmpty()) {
            BaseCurrencyRecalcTable cfg = BaseCurrencyRecalcTables.byName(table);
            List<Map<String, Object>> referenceRows = recalcMapper.selectRowsByIds(
                    cfg, batch.getOrgId(), batch.getTenantId(), ids);
            for (Map<String, Object> row : referenceRows) {
                rows.put(((Number) row.get("row_id")).longValue(), row);
            }
        }
        return rows;
    }

    private BigDecimal rate(BizBaseCurrencySwitchBatch batch, Date date, Map<String, CrossRateDetail> cache) {
        if (date == null) {
            throw new IllegalStateException("COST_PAYLOAD_DATE_MISSING");
        }
        return cache.computeIfAbsent(DateUtil.formatDate(date), key -> exchangeRateService.getCrossRateDetail(
                batch.getFromCurrencyName(), batch.getToCurrencyName(), date)).getCrossRate();
    }

    /**
     * 同一来源的旧、新余额分别换算，差额自然承接六位舍入，避免多层合计与结转相差尾数。
     */
    private void convertReferencedArray(JSONObject payload, String key, Map<Long, BigDecimal> rates) {
        JSONArray array = payload.getJSONArray(key);
        if (array == null) {
            return;
        }
        boolean changes = "layerChanges".equals(key);
        Set<String> allowed = changes ? CHANGE_KEYS : "fifoLayers".equals(key)
                ? Set.of("layerSettlementId", "quantity", "amount") : "layerTransfers".equals(key)
                ? Set.of("sourceLayerId", "publicLayerId", "restoredLayerId", "quantity", "amount")
                : Set.of("layerId", "quantity", "amount", "restoredLayerId");
        List<String> amounts = changes ? List.of("oldAmount", "newAmount") : List.of("amount");
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (!allowed.containsAll(item.keySet()) || amounts.stream().anyMatch(field -> item.get(field) == null)) {
                throw new IllegalStateException("COST_PAYLOAD_SCHEMA_UNSUPPORTED:" + key);
            }
            if ("layerTransfers".equals(key) && (!JHLongUtil.isNotNullOrZero(item.getLong("publicLayerId"))
                    || item.getLong("publicLayerId") < 0 || item.getBigDecimal("quantity") == null
                    || item.getBigDecimal("quantity").signum() <= 0 || item.getBigDecimal("amount").signum() < 0)) {
                throw new IllegalStateException("COST_PAYLOAD_SCHEMA_UNSUPPORTED:" + key);
            }
            if ("layerTransfers".equals(key)) {
                referenceRate(item.getLong("publicLayerId"), rates);
            }
            String referenceKey = "fifoLayers".equals(key) ? "layerSettlementId"
                    : "layerTransfers".equals(key) ? "sourceLayerId" : "layerId";
            Long reference = item.getLong(referenceKey);
            convertFields(item, referenceRate(reference, rates), amounts);
        }
    }

    private BigDecimal referenceRate(Long id, Map<Long, BigDecimal> rates) {
        BigDecimal value = rates.get(id);
        if (value == null) {
            throw new IllegalStateException("COST_PAYLOAD_REFERENCE_MISSING:" + id);
        }
        return value;
    }

    /**
     * FIFO 结转沿真实来源层的换币后增减额重建，不再要求入库日和出库日汇率相同。
     */
    private BigDecimal fifoAmount(Map<String, Object> row, JSONObject payload) {
        JSONArray changes = payload.getJSONArray("layerChanges");
        int type = ((Number) row.get("settlement_type")).intValue();
        if (changes != null && !changes.isEmpty()) {
            BigDecimal delta = BigDecimal.ZERO;
            for (int i = 0; i < changes.size(); i++) {
                JSONObject item = changes.getJSONObject(i);
                delta = delta.add(item.getBigDecimal("newAmount").subtract(item.getBigDecimal("oldAmount")));
            }
            return type == 1 || type == 4 || Boolean.TRUE.equals(payload.getBoolean("undoRestoration"))
                    ? delta.negate() : delta;
        }
        for (String key : List.of("sourceLayerRestores", "fifoLayers", "layerTransfers")) {
            JSONArray array = payload.getJSONArray(key);
            if (array != null && !array.isEmpty()) {
                BigDecimal total = BigDecimal.ZERO;
                for (int i = 0; i < array.size(); i++) {
                    total = total.add(array.getJSONObject(i).getBigDecimal("amount"));
                }
                return total;
            }
        }
        return null;
    }

    private BigDecimal convert(BigDecimal amount, BigDecimal rate) {
        return amount == null ? null : amount.multiply(rate).setScale(6, RoundingMode.HALF_UP);
    }

    private void collectIds(JSONObject payload, String arrayKey, String idKey, Set<Long> ids) {
        JSONArray array = payload.getJSONArray(arrayKey);
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                Long id = array.getJSONObject(i).getLong(idKey);
                if (!JHLongUtil.isNotNullOrZero(id) || id < 0) {
                    throw new IllegalStateException("COST_PAYLOAD_REFERENCE_MISSING:" + arrayKey);
                }
                ids.add(id);
            }
        }
    }

    private void addId(Long id, Set<Long> ids) {
        if (JHLongUtil.isNotNullOrZero(id) && id > 0) {
            ids.add(id);
        }
    }

    private void convertFields(JSONObject object, BigDecimal rate, List<String> fields) {
        for (String field : fields) {
            BigDecimal value = object.getBigDecimal(field);
            if (value != null) {
                object.put(field, value.multiply(rate).setScale(6, RoundingMode.HALF_UP));
            }
        }
    }

    /**
     * FIFO 可执行层增减额与结转同精度相等；不以容差吞掉已存在的金额差异。
     */
    private void verifyAmount(Map<String, Object> row, JSONObject payload, BigDecimal expected) {
        int method = ((Number) row.get("cost_method")).intValue();
        int type = ((Number) row.get("settlement_type")).intValue();
        String methodAmount = method == 1 ? "fifoAmount" : "mwamAmount";
        if (payload.containsKey(methodAmount) && expected.compareTo(payload.getBigDecimal(methodAmount)) != 0) {
            throw new IllegalStateException("COST_PAYLOAD_AMOUNT_MISMATCH:" + row.get("row_id"));
        }
        if (payload.containsKey("amount") && expected.compareTo(payload.getBigDecimal("amount")) != 0) {
            throw new IllegalStateException("COST_PAYLOAD_AMOUNT_MISMATCH:" + row.get("row_id"));
        }
        if (method != 1 || ((Number) row.get("cost_scope_type")).intValue() == 1) {
            return;
        }
        List<BigDecimal> totals = new ArrayList<>();
        JSONArray changes = payload.getJSONArray("layerChanges");
        if (changes != null && !changes.isEmpty() && (type == 1 || type == 3 || type == 4 || type == 5)) {
            BigDecimal delta = BigDecimal.ZERO;
            for (int i = 0; i < changes.size(); i++) {
                JSONObject change = changes.getJSONObject(i);
                delta = delta.add(change.getBigDecimal("newAmount").subtract(change.getBigDecimal("oldAmount")));
            }
            totals.add(type == 1 || type == 4 || Boolean.TRUE.equals(payload.getBoolean("undoRestoration"))
                    ? delta.negate() : delta);
        }
        for (String key : List.of("sourceLayerRestores", "fifoLayers", "layerTransfers")) {
            JSONArray array = payload.getJSONArray(key);
            if (array == null || array.isEmpty()) {
                continue;
            }
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < array.size(); i++) {
                total = total.add(array.getJSONObject(i).getBigDecimal("amount"));
            }
            totals.add(total);
        }
        if (payload.containsKey("amount")) {
            totals.add(payload.getBigDecimal("amount"));
        }
        // 在线退货还原冲销仅保存标记，金额依据是已核实存在的原还原结转，不伪造层变化版本。
        boolean undo = type == 4 && Boolean.TRUE.equals(payload.getBoolean("undoRestoration"));
        if (((type == 1 || type == 3 || type == 4 || type == 5 || type == 6)
                && totals.isEmpty() && !undo && expected.signum() != 0)
                || totals.stream().anyMatch(total -> expected.compareTo(total) != 0)) {
            throw new IllegalStateException("COST_PAYLOAD_LAYER_AMOUNT_MISMATCH:" + row.get("row_id"));
        }
    }
}
