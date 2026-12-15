package com.huake.erp.hr.enums.review;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-23
 */
@Getter
@AllArgsConstructor
public enum PerfReviewTypeEnum {

    FIRST_REVIEW(1, "第一次复审"),
    SECOND_REVIEW(2, "第二次复审");

    private final Integer val;

    private final String desc;

}
