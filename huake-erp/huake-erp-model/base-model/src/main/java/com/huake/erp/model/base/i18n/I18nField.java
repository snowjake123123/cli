package com.huake.erp.model.base.i18n;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 基础类
 *
 * @author heyangyang
 * @since 2025-09-25
 */

@Getter
@Setter
public class I18nField implements Serializable {

    /**
     * 字段名称
     */
    private String filed;

    /**
     * 字段属性
     */
    private I18nFieldProperty property;

}
