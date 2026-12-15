package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考核类型评审
 *
 * @author heyangyang
 * @since 2024-07-24
 */
@Getter
@AllArgsConstructor
public enum PeftExaminationAppraisalTypeEnum {

    POST(1, "岗位"),

    DETP(2, "部门");

    private final int value;

    private final String desc;

}
