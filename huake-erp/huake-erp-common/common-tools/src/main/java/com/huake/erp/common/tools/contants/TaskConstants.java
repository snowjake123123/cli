package com.huake.erp.common.tools.contants;


import java.time.LocalTime;

/**
 * 任务参数
 *
 * @author zhangfan
 * @since 2024-03-29
 */
public final class TaskConstants {
    /**
     * 任务动态首次动态
     */
    public static final String FIRST_TASK_DYNAMIC = "TaskConstants.FIRST_TASK_DYNAMIC";

    public static final String TASK_CREATE = "taskCreate";
    public static final String TASK_BEFORE_STATUS = "taskBeforeStatus";
    public static final String TASK_AFTER_STATUS = "taskAfterStatus";
    /**
     * 任务动态首次动态
     */
    public static final String FIRST_CONFERENCE_DYNAMIC = "TaskConstants.FIRST_CONFERENCE_DYNAMIC";
    /**
     * 任务状态流转记录
     */
    public static final String TASK_STATE_CHANGE = "TaskConstants.TASK_STATE_CHANGE";
    public static final String CONFERENCE_STATE_CHANGE = "TaskConstants.CONFERENCE_STATE_CHANGE";


    /**
     * 计划最大子计划数量
     */
    public static final Integer MAX_SUB_TASK_COUNT = 50;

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

}
