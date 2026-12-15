package com.huake.erp.log.model;

import com.huake.erp.model.base.annotation.FieldType;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 字段变更信息
 * 用于封装字段变更的详细信息
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Data
@Accessors(chain = true)
public class FieldChangeInfo {

    /**
     * 字段名
     */
    private String fieldKey;

    /**
     * 字段标签（中文名称）
     */
    private String fieldLabel;

    /**
     * 字段国际化key
     */
    private String fieldLabelI18n;

    /**
     * 字段类型
     */
    private FieldType fieldType;

    /**
     * 枚举类型
     */
    private String enumType;

    /**
     * 旧值（原始值）
     */
    private Object oldValue;

    /**
     * 新值（原始值）
     */
    private Object newValue;

    /**
     * 旧值（显示文本）
     */
    private String oldValueDisplay;

    /**
     * 新值（显示文本）
     */
    private String newValueDisplay;

    /**
     * 是否发生了变更
     */
    private boolean changed;
}
