package com.huake.erp.model.system.enums;

import lombok.Getter;

/**
 * 打印模板字体大小
 *
 * @author heyangyang
 * @since 2024-06-11
 */
@Getter
public enum PrintFontSizeEnum {

    NINE("9", "9号字体");

    /**
     * 值
     */
    private String value;

    /**
     * 描述
     */
    private String desc;

    PrintFontSizeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
