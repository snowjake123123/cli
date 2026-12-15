package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author wangkai
 */
@Getter
@AllArgsConstructor
public enum ImportResultTypeEnum {

    NORMAL(0, "正常"),
    SUCCESS(1, "成功"),
    ERROR(2, "错误"),
    WARN(3, "示警");

    private final Integer value;
    private final String desc;
}
