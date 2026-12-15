package com.huake.erp.hr.enums.review;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Getter
@AllArgsConstructor
public enum PerfReviewStatusEnum {

    UNCOMPLETED(0, "未开始"),
    PENDING_REVIEW(1, "待复审"),
    CONFIRMED(2, "已作废"),
    COMPLETED(3, "已完成");

    private final Integer val;

    private final String desc;

}
