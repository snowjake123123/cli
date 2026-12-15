package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 离职状态
 *
 * @author lwk
 * @version 1.0
 * @since 2026-05-22
 */
@Getter
public enum HrEmployeeEffectStatusEnum {

    WAIT_EFFECT(1, "待生效"),
    EFFECTED(2, "已生效");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrEmployeeEffectStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
