package com.huake.erp.common.tools.contants;


import java.time.LocalTime;

/**
 * 计划参数
 *
 * @author zhangfan
 * @since 2024-03-29
 */
public final class PlanContants {
    /**
     * 计划动态首次动态
     */
    public static final String FIRST_DYNAMIC = "{}创建了计划";

    /**
     * 计划状态流转记录
     */
    public static final String STATE_CHANGE = "{}将计划状态由{}置为{}";

    /**
     * 计划最大子计划数量
     */
    public static final Integer MAX_SUB_PLAN_COUNT = 5;

    /**
     * 计划最大层级
     */
    public static final Integer MAX_RANK = 3;

    /**
     * 工时计算参数
     */
    public static final LocalTime START_WORK_HOUR = LocalTime.of(9, 0);
    public static final LocalTime END_MORNING_WORK_HOUR = LocalTime.of(12, 0);
    public static final LocalTime START_AFTERNOON_WORK_HOUR = LocalTime.of(14, 0);
    public static final LocalTime END_WORK_HOUR = LocalTime.of(18, 0);


    private PlanContants() {
    }
}
