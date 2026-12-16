package com.huake.erp.agent.field;

import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import com.huake.erp.model.base.vo.agent.AgentFieldDefaultVo;
import com.huake.erp.model.base.vo.agent.AgentFieldIssueVo;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 字段解析结果：已解析的值、采用的默认值、校验问题；各写操作在此基础上补充网页的联动校验
 *
 * <p>GGXM-7458 DES-01：预览、默认值、校验问题与候选值在返回前统一经 {@link AgentSensitiveValue}
 * 清洗，按字段敏感类型脱敏，禁止把真实电话、邮箱、证件、地址或收付款资料带出 CLI。</p>
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
public class AgentFieldResult {

    /** 写操作，如 customer.create（用于问题说明里的命令提示） */
    private final String action;

    /** 字段键 → 解析后的值（按字段清单顺序） */
    private final Map<String, AgentFieldValue> values = new LinkedHashMap<>();

    /** 未填写而采用的默认值 */
    private final List<AgentFieldDefaultVo> defaults = new ArrayList<>();

    /** 校验问题 */
    private final List<AgentFieldIssueVo> issues = new ArrayList<>();

    /** 字段键 → 字段名称 */
    private final Map<String, String> labels = new LinkedHashMap<>();

    /** 字段键 → 敏感类型（出口清洗口径，见字段清单的 sensitive 标记） */
    private final Map<String, AgentSensitiveType> sensitiveTypes = new LinkedHashMap<>();

    public AgentFieldResult(String action) {
        this.action = action;
    }

    /** 字段敏感类型，未标记返回 null */
    public AgentSensitiveType type(String key) {
        return sensitiveTypes.get(key);
    }

    /**
     * 按字段敏感类型清洗输出值（GGXM-7458 DES-01）。
     *
     * @param key   字段键
     * @param value 原始值
     * @return 清洗后的值
     */
    public String clean(String key, String value) {
        return AgentSensitiveValue.clean(value, sensitiveTypes.get(key));
    }

    /** 是否没有任何问题 */
    public boolean ok() {
        return issues.isEmpty();
    }

    /** 解析后的值，未填返回 null */
    public AgentFieldValue get(String key) {
        return values.get(key);
    }

    /** 是否有值（含默认值） */
    public boolean has(String key) {
        return values.containsKey(key);
    }

    /** 文本值，未填返回 null */
    public String text(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? null : v.getText();
    }

    /** 选项或文本的取值，未填返回 null */
    public String value(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? null : v.value();
    }

    /** 整数取值，未填返回 null */
    public Integer intValue(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? null : v.intValue();
    }

    /** 长整数取值（如选项 ID），未填返回 null */
    public Long longValue(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? null : v.longValue();
    }

    /** 数字取值，未填返回 null */
    public BigDecimal decimal(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? null : v.decimalValue();
    }

    /** 选项名称（文本字段为原文），未填返回 null */
    public String label(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? null : v.label();
    }

    /** 多选选项的 ID 列表，未填返回空列表 */
    public List<Long> longValues(String key) {
        AgentFieldValue v = values.get(key);
        return v == null ? List.of() : v.longValues();
    }

    /**
     * 是否填写了某组字段（不计默认值），如是否填写了联系人、包装、货源
     *
     * @param prefix 字段键前缀
     * @return 是否填写
     */
    public boolean provided(String prefix) {
        return values.entrySet().stream().anyMatch(e -> e.getKey().startsWith(prefix) && !e.getValue().isFromDefault());
    }

    /**
     * 丢弃某组字段的值、默认值与缺少必填问题（如没有填写可选的联系人、包装行时不校验其必填）
     *
     * @param prefix 字段键前缀
     */
    public void drop(String prefix) {
        values.keySet().removeIf(k -> k.startsWith(prefix));
        defaults.removeIf(d -> d.getKey().startsWith(prefix));
        issues.removeIf(i -> i.getKey() != null && i.getKey().startsWith(prefix) && AgentIssueReason.MISSING.name().equals(i.getReason()));
    }

    /** 追加一条缺少必填的问题 */
    public void missing(String key, String message) {
        missing(key, message, List.of());
    }

    /** 追加一条缺少必填的问题，附可选值提示 */
    public void missing(String key, String message, List<String> candidates) {
        issues.add(issue(key, labels.getOrDefault(key, key), AgentIssueReason.MISSING, null, message, candidates,
                sensitiveTypes.get(key)));
    }

    /** 追加一条取值有误的问题 */
    public void invalid(String key, String message) {
        issues.add(issue(key, labels.getOrDefault(key, key), AgentIssueReason.INVALID, text(key), message, List.of(),
                sensitiveTypes.get(key)));
    }

    /**
     * 按其他字段显示的字段：显示时必填，不显示时不能填写（网页上看不到）
     *
     * @param key       字段键
     * @param shown     网页上是否显示该字段
     * @param condition 显示条件说明，如「付款条件为按账期收款」
     */
    public void requireWhen(String key, boolean shown, String condition) {
        if (shown && !has(key)) {
            missing(key, condition + "时必填");
        } else if (!shown && has(key)) {
            invalid(key, "不满足「" + condition + "」时网页不显示该字段，请去掉或修改相关字段");
        }
    }

    /**
     * 数字取值范围
     *
     * @param key     字段键（未填写时不校验）
     * @param min     最小值（含）
     * @param max     最大值（含）
     * @param integer 是否要求整数
     */
    public void range(String key, BigDecimal min, BigDecimal max, boolean integer) {
        AgentFieldValue v = values.get(key);
        if (v == null) {
            return;
        }
        BigDecimal n = v.decimalValue();
        if (n.compareTo(min) < 0 || n.compareTo(max) > 0 || integer && n.stripTrailingZeros().scale() > 0) {
            invalid(key, "取值为 " + min.toPlainString() + "～" + max.toPlainString() + (integer ? " 的整数" : ""));
        }
    }

    /** 写入预览：字段名 → 展示值，默认值单列；展示值按字段敏感类型脱敏 */
    public void fillPreview(AgentPreviewData data) {
        values.forEach((key, v) -> data.put(labels.get(key), clean(key, v.display())));
        data.getDefaults().addAll(defaults);
    }

    /**
     * 构造一条字段问题
     *
     * @param key        字段键
     * @param label      字段名称
     * @param reason     问题类型
     * @param value      传入的值
     * @param message    说明
     * @param candidates 可选值或相近候选
     * @param type       字段敏感类型；非空时值与会回显的候选按该类型脱敏
     * @return 问题
     */
    static AgentFieldIssueVo issue(String key, String label, AgentIssueReason reason, String value, String message,
                                   List<String> candidates, AgentSensitiveType type) {
        AgentFieldIssueVo vo = new AgentFieldIssueVo();
        vo.setKey(key);
        vo.setLabel(label);
        vo.setReason(reason.name());
        // 错误信息不得拼回真实敏感值（GGXM-7458 DES-01）
        vo.setValue(AgentSensitiveValue.clean(value, type));
        vo.setMessage(message);
        vo.setCandidates(AgentSensitiveValue.cleanAll(candidates, type));
        return vo;
    }
}
