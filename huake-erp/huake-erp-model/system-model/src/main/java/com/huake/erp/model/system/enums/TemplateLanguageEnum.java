package com.huake.erp.model.system.enums;

import lombok.Getter;

/**
 * 语言类型
 *
 * @author heyangyang
 * @since 2024-06-11
 */
@Getter
public enum TemplateLanguageEnum {

    CHINESE(1, "中文"),

    ENGLISH(2, "英文");


    TemplateLanguageEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 值
     */
    private Integer value;

    /**
     * 描述
     */
    private String desc;

}
