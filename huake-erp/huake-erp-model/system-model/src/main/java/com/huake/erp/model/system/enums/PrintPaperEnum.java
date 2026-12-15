package com.huake.erp.model.system.enums;

import lombok.Getter;

/**
 * 纸张类型
 *
 * @author heyangyang
 * @since 2024-06-11
 */
@Getter
public enum PrintPaperEnum {

    A4(1, "A4");

    /**
     * 纸张类型值
     */
    private Integer value;

    /**
     * 纸张类型描述
     */
    private String desc;

    PrintPaperEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
