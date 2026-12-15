package com.huake.erp.co.service.report.engine;

import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 工作报告提醒节点阶段区间测试
 *
 * @author 苗朝府
 * @since 2026-11-26
 */
class RecordNotifierTest {

    private static final long MINUTE_MILLIS = 60L * 1000L;
    private static final long HOUR_MILLIS = 60L * MINUTE_MILLIS;
    private static final String ALL_NODES = "24H,2H,30M,DEADLINE,OVERDUE";

    private final RecordNotifier notifier = new RecordNotifier();
    private final Date deadline = new Date(1_800_000_000_000L);

    @Test
    void hitsCurrentStageNode() {
        assertEquals(List.of("24H"), hit(-24 * HOUR_MILLIS + MINUTE_MILLIS));
        assertEquals(List.of("24H"), hit(-3 * HOUR_MILLIS));
        assertEquals(List.of("2H"), hit(-2 * HOUR_MILLIS + MINUTE_MILLIS));
        assertEquals(List.of("2H"), hit(-40 * MINUTE_MILLIS));
        assertEquals(List.of("30M"), hit(-30 * MINUTE_MILLIS + MINUTE_MILLIS));
        assertEquals(List.of("DEADLINE"), hit(MINUTE_MILLIS));
    }

    @Test
    void lateScanCatchesCurrentStageOnly() {
        // 任务晚启动或短暂中断后补发当前阶段节点，且同一时刻只命中一个截止前节点
        assertEquals(List.of("24H"), hit(-24 * HOUR_MILLIS + 5 * MINUTE_MILLIS));
        assertEquals(List.of("2H"), hit(-2 * HOUR_MILLIS + 6 * MINUTE_MILLIS));
        assertEquals(List.of("30M"), hit(-10 * MINUTE_MILLIS));
    }

    @Test
    void overdueStartsAfterFullInterval() {
        assertEquals(List.of("DEADLINE"), hit(23 * HOUR_MILLIS));
        assertEquals(List.of("OVERDUE"), hit(24 * HOUR_MILLIS + MINUTE_MILLIS));
    }

    @Test
    void onlyConfiguredNodesExtendStage() {
        // 仅配置 24H 时，24H 阶段持续到截止，晚扫描仍可补发
        assertEquals(List.of("24H"), notifier.hitNodes(deadline,
                new Date(deadline.getTime() - 3 * HOUR_MILLIS), "24H", 24));
    }

    private List<String> hit(long offsetMillis) {
        return notifier.hitNodes(deadline, new Date(deadline.getTime() + offsetMillis), ALL_NODES, 24);
    }
}
