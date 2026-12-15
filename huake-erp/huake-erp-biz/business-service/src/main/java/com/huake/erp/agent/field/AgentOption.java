package com.huake.erp.agent.field;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 字典或档案中的一个可选值
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
public class AgentOption {

    /** 写入用的取值（ID 或编码） */
    private final String value;

    /** 中文名称 */
    private final String label;

    /** 英文名称 */
    private final String labelEn;

    /** 附加信息（如国家所属地理区域），供写入映射使用 */
    private final Map<String, Object> extra = new LinkedHashMap<>();

    public AgentOption(Object value, String label, String labelEn) {
        this.value = value == null ? null : String.valueOf(value);
        this.label = label;
        this.labelEn = labelEn;
    }

    public AgentOption extra(String key, Object val) {
        if (val != null) {
            extra.put(key, val);
        }
        return this;
    }

    /** 附加信息的文本形式，没有返回 null */
    public String extraText(String key) {
        Object v = extra.get(key);
        return v == null ? null : String.valueOf(v);
    }

    public Long longValue() {
        return value == null ? null : Long.valueOf(value);
    }

    /** 展示用：名称（英文名） */
    public String display() {
        if (labelEn != null && !labelEn.isBlank() && !labelEn.equals(label)) {
            return label + "（" + labelEn + "）";
        }
        return label;
    }
}
