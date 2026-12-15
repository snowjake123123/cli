package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONReader;
import com.huake.erp.wms.migration.dao.MigrationCostFrozenResultMapper;
import com.huake.erp.wms.migration.dao.MigrationCostRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 逐分片筛选成本原结果，保留原始JSON、重复记录及同次读取的有效结转身份。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationCostFrozenResultService {
    private final MigrationCostFrozenResultMapper mapper;
    private final MigrationCostRepairTaskMapper originalMapper;

    /**
     * 复用调用方事务逐分片取证；格式化仅消费本次原文，不缓存、不改变业务及验后事务。
     *
     * @param task 原成本任务认证身份
     * @param ids 本页完整结转ID
     * @return 与旧查询同构的冻结结果
     */
    public List<Map<String, Object>> query(InventoryRepairTask task, List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        long started = System.currentTimeMillis();
        log.debug("开始分片读取成本冻结结果，taskId={}，settlements={}", task.getId(), ids.size());
        // 1. 原文只在当前分片内存活；有效身份与原文在同一SQL读视图内获取。
        Set<Long> wanted = new HashSet<>(ids);
        Map<Long, Map<String, Object>> scopes = new LinkedHashMap<>();
        StringBuilder records = new StringBuilder("[");
        AtomicBoolean fallback = new AtomicBoolean();
        AtomicInteger fragments = new AtomicInteger();
        AtomicLong packetLimit = new AtomicLong();
        mapper.fragments(task, ids, context -> {
            fragments.incrementAndGet();
            packetLimit.set(((Number) context.getResultObject().get("maxPacketBytes")).longValue());
            if (!fallback.get() && !appendFragment(context.getResultObject(), wanted, scopes, records)) {
                fallback.set(true);
            }
        });
        String scopeJson = JSON.toJSONString(scopes.values());
        // 预留UTF-8及JDBC字符串转义的最坏空间；超大页沿原查询读取，避免超过数据库包限制。
        if (fragments.get() > 0 && 6L * (records.length() + scopeJson.length()) + 65536 > packetLimit.get()) {
            fallback.set(true);
        }
        if (fallback.get()) {
            // 异常JSON或旧载荷结构交回原SQL解释，不能按应用解析器的宽松规则放行。
            log.warn("冻结分片结构或数据包需沿原查询核验，taskId={}，fragments={}", task.getId(), fragments.get());
            return originalMapper.valuationFrozenResults(task, ids);
        }
        // 2. 数据库只格式化筛出的原始记录，保留原数值精度、转义和BIGINT转换规则。
        records.append(']');
        List<Map<String, Object>> result = records.length() == 2 ? List.of()
                : mapper.normalize(records.toString(), scopeJson);
        log.info("成本冻结结果分片读取完成，taskId={}，settlements={}，fragments={}，results={}，elapsedMs={}",
                task.getId(), ids.size(), fragments.get(), result.size(), System.currentTimeMillis() - started);
        return result;
    }

    private boolean appendFragment(Map<String, Object> fragment, Set<Long> wanted,
                                   Map<Long, Map<String, Object>> scopes, StringBuilder records) {
        Object payloadJsonValid = fragment.get("payloadJsonValid");
        if (!(payloadJsonValid instanceof Number) || ((Number) payloadJsonValid).intValue() != 1) {
            return false;
        }
        long batchId = ((Number) fragment.get("replayBatchId")).longValue();
        if (fragment.get("settlementIds") != null) {
            scopes.put(batchId, Map.of("replayBatchId", batchId,
                    "settlementIds", JSON.parseArray(fragment.get("settlementIds").toString())));
        }
        String payload = (String) fragment.get("payload");
        try (JSONReader reader = JSONReader.of(payload)) {
            reader.getContext().config(JSONReader.Feature.DuplicateKeyValueAsArray);
            if (!reader.nextIfObjectStart()) {
                return false;
            }
            boolean found = false;
            while (!reader.nextIfObjectEnd()) {
                if (!"records".equals(reader.readFieldName())) {
                    reader.skipValue();
                    continue;
                }
                if (found || !reader.nextIfArrayStart()) {
                    return false;
                }
                found = true;
                appendRecords(reader, payload, fragment, wanted, records);
            }
            return found && reader.isEnd();
        } catch (JSONException exception) {
            log.warn("冻结分片解析需回退原SQL，fragmentId={}", fragment.get("fragmentId"), exception);
            return false;
        }
    }

    /**
     * 仅整数ID可提前证明不命中；字符串、小数等候选留给MySQL转换，不能隐藏异常来源。
     */
    private void appendRecords(JSONReader reader, String payload, Map<String, Object> fragment,
                               Set<Long> wanted, StringBuilder records) {
        while (!reader.nextIfArrayEnd()) {
            int start = reader.getOffset() - 1;
            Object value = reader.readAny();
            int end = reader.getOffset() - 1;
            if (!(value instanceof Map<?, ?>)) {
                continue;
            }
            Map<?, ?> frozenRecord = (Map<?, ?>) value;
            if (!frozenRecord.containsKey("settlementId")) {
                continue;
            }
            Object id = frozenRecord.get("settlementId");
            if ((id instanceof Long || id instanceof Integer) && !wanted.contains(((Number) id).longValue())) {
                continue;
            }
            // readAny已越过分隔逗号及空白，切片仍须保留原始数字和字符串的字面表达。
            while (end > start && (Character.isWhitespace(payload.charAt(end - 1)) || payload.charAt(end - 1) == ',')) {
                end--;
            }
            if (records.length() > 1) {
                records.append(',');
            }
            records.append("{\"replayBatchId\":").append(fragment.get("replayBatchId"))
                    .append(",\"fragmentId\":").append(fragment.get("fragmentId"))
                    .append(",\"payloadValid\":").append(JSON.toJSONString(fragment.get("payloadValid")))
                    .append(",\"result\":").append(payload, start, end).append('}');
        }
    }
}
