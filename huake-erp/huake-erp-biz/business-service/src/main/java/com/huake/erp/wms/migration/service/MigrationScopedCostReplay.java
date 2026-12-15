package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 补修历史范围重建，专项严格沿在线均价结转、数量比例和层单价扣额；不访问数据库。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
public class MigrationScopedCostReplay {
    /**
     * 按完整历史时序计算每笔双账及各层终态，不调用在线出库或原迁移回放。
     *
     * @param facts 已证明订单范围的FIFO事实，每行带真实layerId或出库身份
     * @return 结转结果、层终态和按范围隔离的双池终态
     */
    public JSONObject calculate(List<JSONObject> facts) {
        log.debug("开始历史专项时序计算 facts={}", facts == null ? 0 : facts.size());
        require(facts != null && !facts.isEmpty() && facts.stream().allMatch(row -> row != null
                && row.getLocalDateTime("effectiveAt") != null && row.getLong("movementId") != null
                && row.getLong("movementDetailId") != null && row.getString("factKey") != null));
        // 1. 同刻先入后出，稳定主键用于原事实内的确定顺序。
        List<JSONObject> ordered = facts.stream().sorted(Comparator
                .comparing((JSONObject row) -> row.getLocalDateTime("effectiveAt"))
                .thenComparing(row -> row.getInteger("settlementType") == 0 ? 0 : 1)
                .thenComparing(row -> row.getLong("movementId")).thenComparing(row -> row.getLong("movementDetailId"))
                .thenComparing(row -> row.getString("factKey"))).toList();
        Map<String, JSONObject> pools = new LinkedHashMap<>();
        List<JSONObject> layers = new ArrayList<>();
        List<JSONObject> results = new ArrayList<>();
        // 2. 所有状态仅存在于本次计算内；任何非法时序或不足整组拒绝。
        for (JSONObject fact : ordered) {
            String key = scopeKey(fact);
            JSONObject pool = pools.computeIfAbsent(key, ignored -> newPool(fact));
            BigDecimal quantity = fact.getBigDecimal("quantity");
            require(quantity != null && quantity.signum() > 0 && fact.getLocalDateTime("effectiveAt") != null);
            JSONObject result = new JSONObject(fact);
            if (fact.getInteger("settlementType") == 0) {
                BigDecimal amount = fact.getBigDecimal("sourceAmount");
                require(amount != null && amount.signum() >= 0);
                JSONObject layer = new JSONObject(fact);
                layer.put("amount", amount);
                layers.add(layer);
                pool.put("quantity", pool.getBigDecimal("quantity").add(quantity));
                pool.put("fifoAmount", pool.getBigDecimal("fifoAmount").add(amount));
                pool.put("mwamAmount", pool.getBigDecimal("mwamAmount").add(amount));
                pool.put("layerAmount", pool.getBigDecimal("layerAmount").add(amount));
                result.put("fifoAmount", amount);
                result.put("mwamAmount", amount);
                result.put("consumptions", List.of());
            } else {
                require(List.of(1, 4).contains(fact.getInteger("settlementType")));
                require(pool.getBigDecimal("quantity").compareTo(quantity) >= 0);
                // 在线公共FIFO按层生效时间、层主键消费，不以同刻事实的流水主键替代层顺序。
                List<JSONObject> candidates = layers.stream().filter(row -> scopeKey(row).equals(key)
                        && row.getBigDecimal("quantity").signum() > 0)
                        .sorted(Comparator.comparing((JSONObject row) -> row.getLocalDateTime("effectiveAt"))
                                .thenComparing(row -> row.getLong("layerId"))).toList();
                if (fact.getInteger("settlementType") == 4) {
                    candidates = reversalCandidates(fact, layers, candidates);
                }
                BigDecimal average = proportion(pool.getBigDecimal("mwamAmount"), quantity, pool.getBigDecimal("quantity"));
                List<JSONObject> slices = fact.getInteger("costScopeType") == 1
                        ? consumeAverage(candidates, quantity) : consumeFifo(candidates, quantity);
                BigDecimal layerAmount = slices.stream().map(row -> row.getBigDecimal("amount"))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                // 专项双账按池均价记账；层按原单价扣额，两条真实金额轨迹不得互相强平。
                BigDecimal fifo = fact.getInteger("costScopeType") == 1 ? average : layerAmount;
                BigDecimal difference = layerAmount.subtract(fifo);
                pool.put("quantity", pool.getBigDecimal("quantity").subtract(quantity));
                pool.put("fifoAmount", pool.getBigDecimal("fifoAmount").subtract(fifo));
                pool.put("mwamAmount", pool.getBigDecimal("mwamAmount").subtract(average));
                pool.put("layerAmount", pool.getBigDecimal("layerAmount").subtract(layerAmount));
                pool.put("layerConsumptionDifference", pool.getBigDecimal("layerConsumptionDifference").add(difference));
                result.put("fifoAmount", fifo);
                result.put("mwamAmount", average);
                result.put("layerConsumedAmount", layerAmount);
                result.put("layerConsumptionDifference", difference);
                result.put("consumptions", slices);
            }
            validate(pool, layers);
            results.add(result);
        }
        log.debug("历史专项平均重建完成 facts={} layers={} scopes={}", facts.size(), layers.size(), pools.size());
        return JSONObject.of("results", results, "layers", layers, "pools", new ArrayList<>(pools.values()));
    }

    private List<JSONObject> consumeFifo(List<JSONObject> layers, BigDecimal quantity) {
        List<JSONObject> slices = new ArrayList<>();
        BigDecimal remaining = quantity;
        for (JSONObject layer : layers) {
            if (remaining.signum() == 0) {
                break;
            }
            BigDecimal used = remaining.min(layer.getBigDecimal("quantity"));
            BigDecimal amount = used.compareTo(layer.getBigDecimal("quantity")) == 0 ? layer.getBigDecimal("amount")
                    : used.multiply(layer.getBigDecimal("unitCost")).setScale(6, RoundingMode.HALF_UP);
            slices.add(consume(layer, used, amount));
            remaining = remaining.subtract(used);
        }
        require(remaining.signum() == 0);
        return slices;
    }

    /**
     * 公共冲销与在线reverseInboundFifoCandidates一致：原来源层优先，余额不足再取同维度FIFO；专项沿比例扣层。
     */
    private List<JSONObject> reversalCandidates(JSONObject fact, List<JSONObject> allLayers, List<JSONObject> candidates) {
        List<JSONObject> originals = allLayers.stream().filter(row ->
                row.getLong("layerId").equals(fact.getLong("originalLayerId"))
                        && row.getLong("id").equals(fact.getLong("originalSettlementId"))
                        && scopeKey(row).equals(scopeKey(fact))).toList();
        require(originals.size() == 1);
        if (fact.getInteger("costScopeType") == 1) {
            return candidates;
        }
        List<JSONObject> ordered = new ArrayList<>();
        if (originals.get(0).getBigDecimal("quantity").signum() > 0) {
            ordered.add(originals.get(0));
        }
        candidates.stream().filter(row -> !row.getLong("layerId").equals(fact.getLong("originalLayerId")))
                .sorted(Comparator.comparing((JSONObject row) -> row.getLocalDateTime("effectiveAt"))
                        .thenComparing(row -> row.getLong("layerId")))
                .forEach(ordered::add);
        return ordered;
    }

    /**
     * 对齐在线consumeSpecialAverageLayers：前层比例四舍五入，末层接数量尾差，部分扣额按层单价。
     */
    private List<JSONObject> consumeAverage(List<JSONObject> layers, BigDecimal quantity) {
        layers = layers.stream().sorted(Comparator.comparing((JSONObject row) -> row.getLocalDateTime("effectiveAt"))
                .thenComparing(row -> row.getLong("layerId"))).toList();
        BigDecimal total = layers.stream().map(row -> row.getBigDecimal("quantity")).reduce(BigDecimal.ZERO, BigDecimal::add);
        require(total.compareTo(quantity) >= 0);
        BigDecimal remaining = quantity;
        List<JSONObject> slices = new ArrayList<>();
        for (int index = 0; index < layers.size() && remaining.signum() > 0; index++) {
            JSONObject layer = layers.get(index);
            BigDecimal used = index == layers.size() - 1 ? remaining : quantity.multiply(layer.getBigDecimal("quantity"))
                    .divide(total, 6, RoundingMode.HALF_UP).min(remaining);
            if (used.signum() <= 0) {
                continue;
            }
            require(used.compareTo(layer.getBigDecimal("quantity")) <= 0 && layer.getBigDecimal("unitCost") != null
                    && layer.getBigDecimal("unitCost").signum() >= 0);
            BigDecimal amount = used.compareTo(layer.getBigDecimal("quantity")) == 0 ? layer.getBigDecimal("amount")
                    : used.multiply(layer.getBigDecimal("unitCost")).setScale(6, RoundingMode.HALF_UP);
            slices.add(consume(layer, used, amount));
            remaining = remaining.subtract(used);
        }
        require(remaining.signum() == 0);
        return slices;
    }

    private JSONObject consume(JSONObject layer, BigDecimal quantity, BigDecimal amount) {
        layer.put("quantity", layer.getBigDecimal("quantity").subtract(quantity));
        layer.put("amount", layer.getBigDecimal("amount").subtract(amount));
        require(layer.getBigDecimal("quantity").signum() >= 0 && layer.getBigDecimal("amount").signum() >= 0);
        require(layer.getBigDecimal("quantity").signum() > 0 || layer.getBigDecimal("amount").signum() == 0);
        JSONObject slice = JSONObject.of("layerId", layer.get("layerId"), "layerSettlementId", layer.get("id"));
        slice.put("quantity", quantity);
        slice.put("amount", amount);
        return slice;
    }

    private void validate(JSONObject pool, List<JSONObject> layers) {
        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        for (JSONObject layer : layers) {
            if (scopeKey(layer).equals(scopeKey(pool))) {
                quantity = quantity.add(layer.getBigDecimal("quantity"));
                amount = amount.add(layer.getBigDecimal("amount"));
            }
        }
        require(quantity.compareTo(pool.getBigDecimal("quantity")) == 0);
        require(amount.compareTo(pool.getBigDecimal("layerAmount")) == 0
                && pool.getBigDecimal("fifoAmount").signum() >= 0 && pool.getBigDecimal("mwamAmount").signum() >= 0);
        // 累计差仅由逐笔真实扣额生成，逐步精确核对；不使用容差，不修改任一层或池去消差。
        require(pool.getBigDecimal("fifoAmount").subtract(amount)
                .compareTo(pool.getBigDecimal("layerConsumptionDifference")) == 0);
        require(quantity.signum() > 0 || amount.signum() == 0 && pool.getBigDecimal("fifoAmount").signum() == 0
                && pool.getBigDecimal("mwamAmount").signum() == 0);
        require(pool.getInteger("costScopeType") == 0
                ? pool.getBigDecimal("layerConsumptionDifference").signum() == 0
                : pool.getBigDecimal("fifoAmount").compareTo(pool.getBigDecimal("mwamAmount")) == 0);
    }

    private JSONObject newPool(JSONObject source) {
        JSONObject pool = new JSONObject();
        for (String field : List.of("costScopeType", "orderType", "orderId", "orderLineId")) {
            pool.put(field, source.get(field));
        }
        pool.put("quantity", BigDecimal.ZERO);
        pool.put("fifoAmount", BigDecimal.ZERO);
        pool.put("mwamAmount", BigDecimal.ZERO);
        pool.put("layerAmount", BigDecimal.ZERO);
        pool.put("layerConsumptionDifference", BigDecimal.ZERO);
        return pool;
    }

    private BigDecimal proportion(BigDecimal amount, BigDecimal used, BigDecimal quantity) {
        require(amount.signum() >= 0 && used.signum() > 0 && quantity.signum() > 0 && used.compareTo(quantity) <= 0);
        return used.compareTo(quantity) == 0 ? amount : amount.multiply(used).divide(quantity, 6, RoundingMode.HALF_UP);
    }

    /**
     * 生成已在租户组织、SKU和库存类型内隔离的订单范围键。
     *
     * @param row 范围字段
     * @return 完整范围键
     */
    public String scopeKey(JSONObject row) {
        return row.get("costScopeType") + ":" + row.get("orderType") + ":" + row.get("orderId") + ":" + row.get("orderLineId");
    }

    private void require(boolean valid) {
        if (!valid) {
            throw new IllegalArgumentException("COST_SCOPE_HISTORY_REPLAY_UNPROVEN");
        }
    }
}
