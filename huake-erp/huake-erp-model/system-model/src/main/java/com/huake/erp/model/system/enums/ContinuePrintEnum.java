package com.huake.erp.model.system.enums;

import lombok.Getter;

/**
 * 联排打印枚举
 *
 * @author heyangyang
 * @since 2024-06-11
 */
@Getter
public enum ContinuePrintEnum {

    COLLATE(1, "联排打印"),
    SINGLE(2, "单页打印");

    private Integer value;

    private String desc;

    ContinuePrintEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
