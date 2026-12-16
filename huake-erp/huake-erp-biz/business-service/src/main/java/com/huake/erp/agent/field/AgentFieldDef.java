package com.huake.erp.agent.field;

import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 写操作的一个字段：与网页新建表单的一个输入项一一对应
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
public final class AgentFieldDef {

    /** 字段类型 */
    public enum Kind {
        /** 文本 */
        TEXT,
        /** 数字 */
        NUMBER,
        /** 日期 yyyy-MM-dd */
        DATE,
        /** 日期时间 yyyy-MM-dd HH:mm:ss */
        DATETIME,
        /** 是/否 */
        BOOL,
        /** 需匹配字典或档案的选项 */
        OPTION
    }

    private final String key;

    private final String label;

    private final Kind kind;

    private AgentOptionSource source;

    private boolean multiple;

    private int maxLength;

    /** 网页表单写死的必填 */
    private boolean fixedRequired;

    /** 字段配置的「必录」对该字段不生效（如产品档案未开启引用必填校验时的详细信息字段），隐藏仍生效 */
    private boolean configRequiredOff;

    /** 对应「字段配置」的 模块代码.字段代码（任一被设为必录即必填） */
    private final List<String> configPaths = new ArrayList<>();

    /** 依赖字段 key（如省州依赖国家） */
    private String dependsOn;

    /** 未传时的默认值（与网页新建页面一致），入参为已解析字段，返回 null 表示无默认值 */
    private Function<Map<String, AgentFieldValue>, String> defaultValue;

    private String hint;

    /**
     * 敏感类型（GGXM-7458 DES-04）：预览、默认值、校验问题按此类型脱敏；为 null 表示非敏感字段。
     */
    private AgentSensitiveType sensitive;

    private AgentFieldDef(String key, String label, Kind kind) {
        this.key = key;
        this.label = label;
        this.kind = kind;
    }

    public static AgentFieldDef text(String key, String label, int maxLength) {
        AgentFieldDef def = new AgentFieldDef(key, label, Kind.TEXT);
        def.maxLength = maxLength;
        return def;
    }

    public static AgentFieldDef number(String key, String label) {
        return new AgentFieldDef(key, label, Kind.NUMBER);
    }

    public static AgentFieldDef date(String key, String label) {
        return new AgentFieldDef(key, label, Kind.DATE);
    }

    public static AgentFieldDef datetime(String key, String label) {
        return new AgentFieldDef(key, label, Kind.DATETIME);
    }

    public static AgentFieldDef bool(String key, String label) {
        return new AgentFieldDef(key, label, Kind.BOOL);
    }

    public static AgentFieldDef option(String key, String label, AgentOptionSource source) {
        AgentFieldDef def = new AgentFieldDef(key, label, Kind.OPTION);
        def.source = source;
        return def;
    }

    public AgentFieldDef multiple() {
        this.multiple = true;
        return this;
    }

    public AgentFieldDef required() {
        this.fixedRequired = true;
        return this;
    }

    public AgentFieldDef config(String... paths) {
        Collections.addAll(this.configPaths, paths);
        return this;
    }

    public AgentFieldDef configRequiredOff(boolean off) {
        this.configRequiredOff = off;
        return this;
    }

    public AgentFieldDef dependsOn(String key) {
        this.dependsOn = key;
        return this;
    }

    public AgentFieldDef defaultValue(Function<Map<String, AgentFieldValue>, String> fn) {
        this.defaultValue = fn;
        return this;
    }

    public AgentFieldDef defaultValue(String value) {
        this.defaultValue = resolved -> value;
        return this;
    }

    public AgentFieldDef hint(String hint) {
        this.hint = hint;
        return this;
    }

    /**
     * 标记字段敏感类型：CLI 出口的预览、默认值、校验问题与候选值按该类型脱敏。
     *
     * @param type 敏感类型
     * @return 当前字段
     */
    public AgentFieldDef sensitive(AgentSensitiveType type) {
        this.sensitive = type;
        return this;
    }
}
