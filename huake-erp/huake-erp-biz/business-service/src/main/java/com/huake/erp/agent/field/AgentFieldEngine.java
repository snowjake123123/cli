package com.huake.erp.agent.field;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentFieldDefaultVo;
import com.huake.erp.model.base.vo.agent.AgentFieldIssueVo;
import com.huake.erp.model.base.vo.agent.AgentFieldOptionRespVo;
import com.huake.erp.model.base.vo.agent.AgentFieldRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 写操作字段引擎：按网页新建表单口径解析字段、匹配字典、带出默认值、校验必填（页面固定必填 + 本组织字段配置必录）
 *
 * <p>引擎只做与单个字段相关的通用校验；字段之间的联动规则（如付款条件决定哪些字段必填）由各写操作的 FieldMapper 补充。</p>
 *
 * @author kian
 * @since 2026-10-30
 */
@Service
@RequiredArgsConstructor
public class AgentFieldEngine {

    /** 多选分隔符 */
    private static final String MULTI_SPLIT = "[,，;；、]";

    private static final Set<String> TRUE_TEXT = Set.of("1", "true", "yes", "y", "是");

    private static final Set<String> FALSE_TEXT = Set.of("0", "false", "no", "n", "否");

    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final int DATE_LENGTH = 10;

    private static final int DATETIME_NO_SECOND_LENGTH = 16;

    /** 可选值查询最多返回条数 */
    private static final int OPTION_LIMIT = 50;

    private static final String REQUIRED_FIXED = "页面固定必填";

    private static final String REQUIRED_CONFIG = "字段配置必录";

    private final AgentFieldConfigService configService;

    /**
     * 解析并校验字段
     *
     * @param set   字段清单
     * @param input 字段键 → 原始值（键不区分大小写）
     * @return 解析结果
     */
    public AgentFieldResult evaluate(AgentFieldSet set, Map<String, String> input) {
        AgentFieldResult result = new AgentFieldResult(set.getAction());
        Map<String, String> normalized = normalizeKeys(set, input, result);
        Map<String, AgentFieldConfigService.FieldSetting> settings = settings(set);
        for (AgentFieldDef def : set.getFields()) {
            result.getLabels().put(def.getKey(), def.getLabel());
            if (def.getSensitive() != null) {
                result.getSensitiveTypes().put(def.getKey(), def.getSensitive());
            }
            String raw = CharSequenceUtil.trim(normalized.get(def.getKey()));
            if (hidden(def, settings)) {
                if (CharSequenceUtil.isNotBlank(raw)) {
                    addIssue(result, def, AgentIssueReason.HIDDEN, raw, "本组织字段配置已隐藏该字段，网页上也无法填写，请去掉该字段", List.of());
                }
                continue;
            }
            boolean fromDefault = false;
            if (CharSequenceUtil.isBlank(raw) && def.getDefaultValue() != null) {
                raw = CharSequenceUtil.trim(def.getDefaultValue().apply(result.getValues()));
                fromDefault = CharSequenceUtil.isNotBlank(raw);
            }
            if (CharSequenceUtil.isBlank(raw)) {
                String requiredBy = required(def, settings);
                if (requiredBy != null) {
                    addIssue(result, def, AgentIssueReason.MISSING, null,
                            "必填（" + requiredBy + "），请向用户确认" + hintSuffix(def),
                            candidates(def, null, result.getValues()));
                }
                continue;
            }
            AgentFieldValue value = parse(def, raw, fromDefault, result);
            if (value == null) {
                continue;
            }
            result.getValues().put(def.getKey(), value);
            if (fromDefault) {
                AgentFieldDefaultVo d = new AgentFieldDefaultVo();
                d.setKey(def.getKey());
                d.setLabel(def.getLabel());
                // 默认值可能来自联系人电话等敏感数据，出口前按字段敏感类型脱敏（GGXM-7458 DES-01）
                d.setValue(AgentSensitiveValue.clean(value.display(), def.getSensitive()));
                result.getDefaults().add(d);
            }
        }
        return result;
    }

    /**
     * 字段清单说明（含本组织必录与默认值），不列出本组织已隐藏的字段
     *
     * @param set 字段清单
     * @return 字段说明
     */
    public List<AgentFieldRespVo> describe(AgentFieldSet set) {
        Map<String, AgentFieldConfigService.FieldSetting> settings = settings(set);
        List<AgentFieldRespVo> list = new ArrayList<>();
        for (AgentFieldDef def : set.getFields()) {
            if (hidden(def, settings)) {
                continue;
            }
            AgentFieldRespVo vo = new AgentFieldRespVo();
            vo.setKey(def.getKey());
            vo.setLabel(def.getLabel());
            vo.setKind(def.getKind().name());
            vo.setSource(def.getSource() == null ? null : def.getSource().name());
            String requiredBy = required(def, settings);
            vo.setRequired(requiredBy != null);
            vo.setRequiredBy(requiredBy);
            // 依赖其他字段的默认值（如按海关编码带出）此处无法确定
            vo.setDefaultValue(def.getDefaultValue() == null || def.getDependsOn() != null ? null : def.getDefaultValue().apply(Map.of()));
            vo.setMultiple(def.isMultiple());
            vo.setDependsOn(def.getDependsOn());
            vo.setHint(def.getHint());
            // 字段说明里的默认值同样按敏感类型脱敏
            vo.setDefaultValue(AgentSensitiveValue.clean(vo.getDefaultValue(), def.getSensitive()));
            list.add(vo);
        }
        return list;
    }

    /**
     * 某个选项字段的可选值
     *
     * @param set     字段清单
     * @param key     字段键
     * @param parents 依赖字段的值（如查省州时传国家）
     * @param keyword 关键字，为空返回前若干项
     * @return 可选值
     */
    public BaseResult<List<AgentFieldOptionRespVo>> options(AgentFieldSet set, String key, Map<String, String> parents, String keyword) {
        AgentFieldDef def = set.field(key).orElse(null);
        if (def == null || def.getSource() == null) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, key + " 不是选项字段");
        }
        AgentFieldResult resolved = new AgentFieldResult(set.getAction());
        for (AgentFieldDef parent : parentChain(set, def)) {
            String raw = parents == null ? null : CharSequenceUtil.trim(parents.get(parent.getKey()));
            if (CharSequenceUtil.isBlank(raw)) {
                return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID,
                        def.getLabel() + " 依赖 " + parent.getLabel() + "，请用 --parent " + parent.getKey() + "=值 传入");
            }
            resolved.getLabels().put(parent.getKey(), parent.getLabel());
            AgentFieldValue value = parse(parent, raw, false, resolved);
            if (value != null) {
                resolved.getValues().put(parent.getKey(), value);
            }
        }
        if (!resolved.ok()) {
            return fail(set, resolved);
        }
        String kw = AgentOptionMatcher.normalize(keyword);
        List<AgentFieldOptionRespVo> list = def.getSource().options(resolved.getValues()).stream()
                .filter(o -> kw.isEmpty() || AgentOptionMatcher.normalize(o.getLabel()).contains(kw)
                        || AgentOptionMatcher.normalize(o.getLabelEn()).contains(kw) || kw.equals(AgentOptionMatcher.normalize(o.getValue())))
                .limit(OPTION_LIMIT)
                .map(o -> {
                    AgentFieldOptionRespVo vo = new AgentFieldOptionRespVo();
                    vo.setValue(o.getValue());
                    vo.setLabel(o.getLabel());
                    vo.setLabelEn(o.getLabelEn());
                    return vo;
                }).toList();
        return BaseResult.ofSuccess(list);
    }

    /**
     * 校验失败的统一返回（87026，data 为问题清单）
     *
     * @param set    字段清单
     * @param result 含问题的解析结果
     * @param <T>    返回数据类型
     * @return 失败结果
     */
    @SuppressWarnings("unchecked")
    public <T> BaseResult<T> fail(AgentFieldSet set, AgentFieldResult result) {
        BaseResult<?> fail = BaseResult.ofFail(AgentErrorCode.FIELDS_INVALID.getCode(), AgentErrorCode.FIELDS_INVALID.getMessage(),
                result.getIssues(), summary(result.getIssues()), set.getAction());
        return (BaseResult<T>) fail;
    }

    /** 入参键按字段清单归一（不区分大小写），不支持的键记为问题 */
    private static Map<String, String> normalizeKeys(AgentFieldSet set, Map<String, String> input, AgentFieldResult result) {
        Map<String, String> normalized = new LinkedHashMap<>();
        if (input == null) {
            return normalized;
        }
        input.forEach((key, value) -> {
            if (key == null) {
                return;
            }
            AgentFieldDef def = set.field(key.trim()).orElse(null);
            if (def == null) {
                result.getIssues().add(AgentFieldResult.issue(key, null, AgentIssueReason.UNKNOWN, value,
                        "不支持的字段", List.of(), null));
                return;
            }
            normalized.put(def.getKey(), value);
        });
        return normalized;
    }

    /** 依赖链（最上层在前），如城市 → [国家, 省州] */
    private static List<AgentFieldDef> parentChain(AgentFieldSet set, AgentFieldDef def) {
        List<AgentFieldDef> chain = new ArrayList<>();
        String parentKey = def.getDependsOn();
        while (parentKey != null) {
            AgentFieldDef parent = set.field(parentKey).orElse(null);
            if (parent == null) {
                break;
            }
            chain.add(0, parent);
            parentKey = parent.getDependsOn();
        }
        return chain;
    }

    private AgentFieldValue parse(AgentFieldDef def, String raw, boolean fromDefault, AgentFieldResult result) {
        switch (def.getKind()) {
            case TEXT -> {
                if (def.getMaxLength() > 0 && raw.length() > def.getMaxLength()) {
                    return invalid(result, def, raw, "最多 " + def.getMaxLength() + " 个字符");
                }
                return new AgentFieldValue(raw, null, fromDefault);
            }
            case NUMBER -> {
                try {
                    return new AgentFieldValue(new BigDecimal(raw).toPlainString(), null, fromDefault);
                } catch (NumberFormatException e) {
                    return invalid(result, def, raw, "需要数字");
                }
            }
            case DATE -> {
                try {
                    return new AgentFieldValue(LocalDate.parse(raw).toString(), null, fromDefault);
                } catch (DateTimeParseException e) {
                    return invalid(result, def, raw, "日期格式为 yyyy-MM-dd");
                }
            }
            case DATETIME -> {
                String normalized = normalizeDateTime(raw);
                return normalized == null ? invalid(result, def, raw, "日期时间格式为 yyyy-MM-dd HH:mm:ss")
                        : new AgentFieldValue(normalized, null, fromDefault);
            }
            case BOOL -> {
                String t = raw.toLowerCase(Locale.ROOT);
                if (TRUE_TEXT.contains(t)) {
                    return new AgentFieldValue("true", List.of(new AgentOption("true", "是", "Yes")), fromDefault);
                }
                if (FALSE_TEXT.contains(t)) {
                    return new AgentFieldValue("false", List.of(new AgentOption("false", "否", "No")), fromDefault);
                }
                return invalid(result, def, raw, "取值为 是 或 否");
            }
            default -> {
                return parseOption(def, raw, fromDefault, result);
            }
        }
    }

    /** 支持 yyyy-MM-dd、yyyy-MM-dd HH:mm、yyyy-MM-dd HH:mm:ss（日期与时间之间可用 T） */
    private static String normalizeDateTime(String raw) {
        String t = raw.trim().replace('T', ' ');
        try {
            if (t.length() == DATE_LENGTH) {
                return LocalDate.parse(t) + " 00:00:00";
            }
            if (t.length() == DATETIME_NO_SECOND_LENGTH) {
                t = t + ":00";
            }
            return LocalDateTime.parse(t, DATETIME).format(DATETIME);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private AgentFieldValue parseOption(AgentFieldDef def, String raw, boolean fromDefault, AgentFieldResult result) {
        if (def.getDependsOn() != null && !result.has(def.getDependsOn())) {
            return invalid(result, def, raw, "需先填写 " + result.getLabels().getOrDefault(def.getDependsOn(), def.getDependsOn()));
        }
        List<String> parts = def.isMultiple()
                ? Arrays.stream(raw.split(MULTI_SPLIT)).map(String::trim).filter(CharSequenceUtil::isNotBlank).distinct().toList()
                : List.of(raw);
        List<AgentOption> matched = new ArrayList<>();
        for (String part : parts) {
            AgentOption option = def.getSource().match(part, result.getValues());
            if (option == null) {
                addIssue(result, def, AgentIssueReason.INVALID, part,
                        "在「" + def.getSource().name() + "」中找不到唯一匹配，请从候选中选择",
                        candidates(def, part, result.getValues()));
                return null;
            }
            matched.add(option);
        }
        return new AgentFieldValue(raw, matched, fromDefault);
    }

    private static AgentFieldValue invalid(AgentFieldResult result, AgentFieldDef def, String raw, String message) {
        addIssue(result, def, AgentIssueReason.INVALID, raw, message, List.of());
        return null;
    }

    private static void addIssue(AgentFieldResult result, AgentFieldDef def, AgentIssueReason reason, String value, String message,
                                 List<String> candidates) {
        result.getIssues().add(AgentFieldResult.issue(def.getKey(), def.getLabel(), reason, value, message, candidates,
                def.getSensitive()));
    }

    /** 选项字段的相近候选；依赖字段未填时无法给出 */
    private static List<String> candidates(AgentFieldDef def, String raw, Map<String, AgentFieldValue> resolved) {
        if (def.getSource() == null || (def.getDependsOn() != null && !resolved.containsKey(def.getDependsOn()))) {
            return List.of();
        }
        return AgentOptionMatcher.candidates(raw, def.getSource().options(resolved));
    }

    /** 必填依据：页面固定必填、字段配置必录；不必填返回 null */
    private static String required(AgentFieldDef def, Map<String, AgentFieldConfigService.FieldSetting> settings) {
        if (def.isFixedRequired()) {
            return REQUIRED_FIXED;
        }
        if (def.isConfigRequiredOff()) {
            return null;
        }
        boolean configRequired = def.getConfigPaths().stream().map(settings::get).filter(Objects::nonNull)
                .anyMatch(AgentFieldConfigService.FieldSetting::required);
        return configRequired ? REQUIRED_CONFIG : null;
    }

    /** 字段配置中该字段被隐藏（页面不显示，无法填写），页面固定必填项不受影响 */
    private static boolean hidden(AgentFieldDef def, Map<String, AgentFieldConfigService.FieldSetting> settings) {
        if (def.isFixedRequired() || def.getConfigPaths().isEmpty()) {
            return false;
        }
        List<AgentFieldConfigService.FieldSetting> list = def.getConfigPaths().stream().map(settings::get).filter(Objects::nonNull).toList();
        return !list.isEmpty() && list.stream().noneMatch(AgentFieldConfigService.FieldSetting::show);
    }

    /** 本组织字段配置；没有字段配置的写操作（如联系记录）不查询 */
    private Map<String, AgentFieldConfigService.FieldSetting> settings(AgentFieldSet set) {
        if (set.getBillCode() == null) {
            return Map.of();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        return configService.settings(user == null ? null : user.getOrgId(), set.getBillCode());
    }

    private static String hintSuffix(AgentFieldDef def) {
        return CharSequenceUtil.isBlank(def.getHint()) ? "" : "（" + def.getHint() + "）";
    }

    /** 错误信息摘要：缺少必填 xx、xx；取值有误 xx */
    private static String summary(List<AgentFieldIssueVo> issues) {
        String missingName = AgentIssueReason.MISSING.name();
        String missing = issues.stream().filter(i -> missingName.equals(i.getReason()))
                .map(AgentFieldIssueVo::getLabel).collect(Collectors.joining("、"));
        String invalid = issues.stream().filter(i -> !missingName.equals(i.getReason()))
                .map(i -> CharSequenceUtil.blankToDefault(i.getLabel(), i.getKey())).collect(Collectors.joining("、"));
        List<String> parts = new ArrayList<>();
        if (!missing.isEmpty()) {
            parts.add("缺少必填 " + missing);
        }
        if (!invalid.isEmpty()) {
            parts.add("取值有误 " + invalid);
        }
        return String.join("；", parts);
    }
}
