package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.wms.migration.model.MigrationCostRepairPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 公共与专项共用完整来源证明及在线计价口径，不保留第二套公共层消费算法。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigrationAlgorithmCostRepairPlanner {
    /**
     * 系统估值订正标记，原冻结分片永不改写。
     */
    public static final String CORRECTION_FIELD = "algorithmValuationCorrection";
    private final MigrationHistoricalScopeCostPlanner scopePlanner;

    /**
     * 使用同一完整组规划器执行公共FIFO和专项均价，保留冻结原文与原业务金额。
     * 原公共schema1订正仍由完整组版本校验拒绝，不按schema2重新解释旧命令。
     *
     * @param group 完整SKU仓别组及双库来源、结转、层池和封存结果
     * @param operatorId 原任务操作人
     * @return 整组原子计划；来源不足保持阻塞，已完成schema2纠正零写幂等验证
     */
    public MigrationCostRepairPlan plan(JSONObject group, Long operatorId) {
        log.debug("开始统一公共及专项算法纠正 target={}", group.get("targetId"));
        MigrationCostRepairPlan plan = scopePlanner.plan(group, operatorId);
        log.debug("统一算法纠正完成 target={} status={} reason={}", group.get("targetId"),
                plan.getResult().getStatus(), plan.getResult().getReasonCode());
        return plan;
    }
}
