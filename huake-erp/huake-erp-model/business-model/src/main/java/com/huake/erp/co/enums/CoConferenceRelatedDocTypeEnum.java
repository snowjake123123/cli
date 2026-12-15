package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会议关联项类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-02
 */
@Getter
@AllArgsConstructor
public enum CoConferenceRelatedDocTypeEnum {

    /**
     * 会议关联项类型枚举
     */
    MEETING(0, 1, "会议"),
    SUMMARY(1, 5, "纪要"),
    RESOLUTION(2, 6, "决议"),
    REVIEW(3, 7, "复盘"),
    TASK(4, 3, "任务"),
    PLAN(5, 2, "计划"),
    TARGET(6, 4, "目标"),
    ANNEX(7, 8, "附件");

    private final Integer val;

    private final Integer correlationType;

    private final String desc;


    public static Integer getCorrelationType(Integer val) {
        for (CoConferenceRelatedDocTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.correlationType;
            }
        }
        return null;
    }

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceRelatedDocTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }


    /**
     * 根据类型值判断是否是纪要、决议
     *
     * @param val 类型值
     * @return ture 是
     */
    public static boolean isSummaryAndResolution(Integer val) {
        if (SUMMARY.getVal().equals(val)) {
            return true;
        }
        return RESOLUTION.getVal().equals(val);
    }

    /**
     * 根据类型值判断是否是纪要、决议、复盘
     *
     * @param val 类型值
     * @return ture 是
     */
    public static boolean isSummaryResolutionAndReview(Integer val) {
        if (SUMMARY.getVal().equals(val)) {
            return true;
        }
        if (RESOLUTION.getVal().equals(val)) {
            return true;
        }
        return REVIEW.getVal().equals(val);
    }

    /**
     * 根据类型值判断是否是任务、计划、目标
     *
     * @param val 类型值
     * @return ture 是
     */
    public static boolean isTaskPlanAndTarget(Integer val) {
        if (TASK.getVal().equals(val)) {
            return true;
        }
        if (PLAN.getVal().equals(val)) {
            return true;
        }
        return TARGET.getVal().equals(val);
    }

}
