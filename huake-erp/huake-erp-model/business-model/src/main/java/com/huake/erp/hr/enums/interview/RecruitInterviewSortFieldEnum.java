package com.huake.erp.hr.enums.interview;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 面试管理列表排序字段枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-04
 */
@Getter
@AllArgsConstructor
public enum RecruitInterviewSortFieldEnum {

    INTERVIEW_TIME(0, "rim.interview_time"),
    WORK_EXPERIENCE(1, "rrm.work_experience"),
    CREATE_TIME(2, "rim.create_time"),
    UPDATE_TIME(3, "rim.update_time");

    private final Integer val;

    private final String desc;

    public static String getDesc(Integer val) {
        for (RecruitInterviewSortFieldEnum typeEnum : RecruitInterviewSortFieldEnum.values()) {
            if (typeEnum.val.equals(val)) {
                return typeEnum.desc;
            }
        }
        return null;
    }
}
