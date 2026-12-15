package com.huake.erp.agent.field;

import cn.hutool.core.collection.CollUtil;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 一个字段解析后的值
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
public class AgentFieldValue {

    /** 原始文本（去首尾空格） */
    private final String text;

    /** 选项类字段匹配到的选项（多选为多个） */
    private final List<AgentOption> options;

    /** 是否采用了默认值 */
    private final boolean fromDefault;

    public AgentFieldValue(String text, List<AgentOption> options, boolean fromDefault) {
        this.text = text;
        this.options = options == null ? List.of() : options;
        this.fromDefault = fromDefault;
    }

    /** 单选选项 */
    public AgentOption option() {
        return CollUtil.isEmpty(options) ? null : options.get(0);
    }

    /** 单选选项的取值 */
    public String value() {
        AgentOption option = option();
        return option == null ? text : option.getValue();
    }

    /** 取值的整数形式（选项取值或数字文本） */
    public Long longValue() {
        String v = value();
        return v == null || v.isBlank() ? null : new BigDecimal(v).longValue();
    }

    /** 取值的整数形式（选项取值或数字文本） */
    public Integer intValue() {
        String v = value();
        return v == null || v.isBlank() ? null : new BigDecimal(v).intValue();
    }

    public BigDecimal decimalValue() {
        return text == null || text.isBlank() ? null : new BigDecimal(text);
    }

    public String label() {
        AgentOption option = option();
        return option == null ? text : option.getLabel();
    }

    public String labelEn() {
        AgentOption option = option();
        return option == null ? null : option.getLabelEn();
    }

    public List<Long> longValues() {
        return options.stream().map(AgentOption::longValue).collect(Collectors.toList());
    }

    /** 预览展示文本 */
    public String display() {
        if (CollUtil.isEmpty(options)) {
            return text;
        }
        return options.stream().map(AgentOption::display).collect(Collectors.joining("、"));
    }
}
