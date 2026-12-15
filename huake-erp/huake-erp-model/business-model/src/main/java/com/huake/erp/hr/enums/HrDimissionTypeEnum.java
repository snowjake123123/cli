package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 离职类别枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-04
 */
@Getter
public enum HrDimissionTypeEnum {

    /**
     * 离职类别
     */
    RESIGNATION(1, "辞职"),
    DISMISS(2, "辞退"),
    VOLUNTARY_TURNOVER(3, "自动离职"),
    EXPIRATION_OF_CONTRACT(4, "合同到期"),
    RETIREMENT(5, "退休");

    /**
     * 枚举值
     */
    private final Integer val;

    /**
     * 枚举描述
     */
    private final String desc;

    HrDimissionTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
