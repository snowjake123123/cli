package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import com.huake.erp.wms.migration.model.MigrationCostRepairCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 提交后记录实际变更行；完整来源组证据保留数据库审计，避免重复输出巨量事实。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
public class MigrationCostRepairLogService {
    /**
     * 输出逐对象提交回执以及实际变化行，不截断已修改业务字段。
     *
     * @param event 成功提交事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void committed(MigrationCostRepairCompletedEvent event) {
        log.info("成本补修页分段耗时，task={}，items={}，beforeCommitMs={}，phasesMs={}（不含事务提交）",
                event.taskId(), event.items().size(), event.elapsedMs(), event.phaseElapsedMs());
        for (InventoryRepairItemRespDto row : event.items()) {
            log.info("成本补修已提交，task={}，target={}，step={}，status={}，reason={}，updatedRows={}，"
                            + "digest={}，verified={}，elapsedMs={}", event.taskId(), row.getTargetId(), row.getStep(),
                    row.getStatus(), row.getReasonCode(), row.getUpdatedRows(), row.getEvidenceDigest(),
                    row.getStatus() == 1 || row.getStatus() == 2, event.elapsedMs());
            if (row.getStatus() == 1) {
                logChanges(event.taskId(), row);
            }
        }
    }

    private void logChanges(Long taskId, InventoryRepairItemRespDto item) {
        JSONObject before = JSON.parseObject(item.getBeforePayload());
        JSONObject after = JSON.parseObject(item.getAfterPayload());
        if (before.containsKey("target")) {
            JSONObject oldPayload = JSON.parseObject(before.getJSONObject("target").getString("payload"));
            JSONObject newPayload = JSON.parseObject(after.getJSONObject("target").getString("payload"));
            log.info("成本证据已修订，task={}，target={}，field=result_payload.layerChanges，before={}，after={}",
                    taskId, item.getTargetId(), oldPayload.get("layerChanges"), newPayload.get("layerChanges"));
            return;
        }
        logRows(taskId, item.getTargetId(), "layers", before, after);
        logRows(taskId, item.getTargetId(), "pools", before, after);
    }

    private void logRows(Long taskId, Long targetId, String table, JSONObject before, JSONObject after) {
        Map<Long, JSONObject> oldRows = before.getJSONArray(table).toJavaList(JSONObject.class).stream()
                .collect(Collectors.toMap(row -> row.getLong("id"), Function.identity()));
        List<JSONObject> changed = changedRows(oldRows, after.getJSONArray(table).toJavaList(JSONObject.class));
        for (JSONObject row : changed) {
            log.info("成本行已修订，task={}，target={}，table={}，rowId={}，before={}，after={}",
                    taskId, targetId, table, row.getLong("id"), oldRows.get(row.getLong("id")), row);
        }
    }

    /**
     * 从完整审计中投影实际变化行；新增行保留全部查询字段，不丢量额和来源。
     *
     * @param before 原行索引
     * @param after  验后行
     * @return 实际变化及新增行
     */
    List<JSONObject> changedRows(Map<Long, JSONObject> before, List<JSONObject> after) {
        return after.stream().filter(row -> !Objects.equals(before.get(row.getLong("id")), row)).toList();
    }
}
