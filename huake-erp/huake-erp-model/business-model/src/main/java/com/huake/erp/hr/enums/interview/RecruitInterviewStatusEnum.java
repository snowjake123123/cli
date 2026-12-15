package com.huake.erp.hr.enums.interview;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 面试管理状态枚举
 * 面试状态
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-04
 */
@Getter
@AllArgsConstructor
public enum RecruitInterviewStatusEnum {

    NOT_STARTED(1, "未开始"),
    COMPLETED(2, "已完成");

    private final Integer val;

    private final String desc;

}
