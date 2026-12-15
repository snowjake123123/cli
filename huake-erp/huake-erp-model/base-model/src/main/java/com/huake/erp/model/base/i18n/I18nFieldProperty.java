package com.huake.erp.model.base.i18n;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 字段属性
 *
 * @author heyangyang
 * @since 2025-09-25
 */

@Getter
@Setter
public class I18nFieldProperty implements Serializable {

    /**
     * 字段类型
     */
    private String type;

    /**
     * 字段值
     */
    private String value;

    /**
     * 日期 / 数字类型的格式化
     */
    private String formatKey;

}
