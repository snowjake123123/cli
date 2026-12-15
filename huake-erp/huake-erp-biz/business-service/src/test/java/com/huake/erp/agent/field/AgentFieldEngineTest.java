package com.huake.erp.agent.field;

import com.huake.erp.model.base.vo.agent.AgentFieldIssueVo;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 字段引擎：必填、默认值、字典匹配、依赖顺序、格式校验（不涉及字段配置，billCode 为空）
 *
 * @author kian
 * @since 2026-10-30
 */
class AgentFieldEngineTest {

    private final AgentFieldEngine engine = new AgentFieldEngine(null);

    private static final AgentOptionSource COUNTRY = AgentOptionSources.of("国家", resolved -> List.of(
            new AgentOption(1L, "中国", "China"), new AgentOption(2L, "美国", "United States")));

    private static final AgentOptionSource PROVINCE = AgentOptionSources.of("省州", resolved -> {
        AgentFieldValue country = resolved.get("country");
        return country != null && "1".equals(country.value()) ? List.of(new AgentOption(11L, "广东", "Guangdong")) : List.of();
    });

    private static final AgentOptionSource TAGS = AgentOptionSources.of("标签", resolved -> List.of(
            new AgentOption("a", "重点", null), new AgentOption("b", "老客户", null), new AgentOption("c", "重点", null)));

    private static AgentFieldSet set() {
        return new AgentFieldSet("test.create", null, List.of(
                AgentFieldDef.text("name", "名称", 5).required(),
                AgentFieldDef.option("country", "国家", COUNTRY).required(),
                AgentFieldDef.option("province", "省州", PROVINCE).dependsOn("country"),
                AgentFieldDef.option("level", "等级", AgentOptionSources.of("等级", r -> List.of(new AgentOption("1", "1星", null))))
                        .required().defaultValue("1"),
                AgentFieldDef.option("tags", "标签", TAGS).multiple(),
                AgentFieldDef.bool("vip", "VIP"),
                AgentFieldDef.datetime("startTime", "开始时间"),
                AgentFieldDef.number("amount", "金额")));
    }

    @Test
    void missingRequiredAndUnknownKey() {
        AgentFieldResult r = engine.evaluate(set(), Map.of("foo", "x"));
        assertFalse(r.ok());
        assertEquals(List.of("foo:UNKNOWN", "name:MISSING", "country:MISSING"), keysAndReasons(r));
        // 缺少的选项字段带出可选值
        assertEquals(2, issue(r, "country").getCandidates().size());
    }

    @Test
    void defaultValueIsRecorded() {
        AgentFieldResult r = engine.evaluate(set(), Map.of("name", "ACME", "country", "china"));
        assertTrue(r.ok(), () -> keysAndReasons(r).toString());
        assertEquals("1", r.value("level"));
        assertEquals(1, r.getDefaults().size());
        assertEquals("level", r.getDefaults().get(0).getKey());
        assertTrue(r.get("level").isFromDefault());
        assertFalse(r.provided("level"));
    }

    @Test
    void optionMatchesValueLabelOrEnglishAndKeysAreCaseInsensitive() {
        AgentFieldResult r = engine.evaluate(set(), Map.of("NAME", "ACME", "Country", "United States"));
        assertTrue(r.ok());
        assertEquals(2L, r.longValue("country"));
        assertEquals("美国", r.label("country"));
    }

    @Test
    void dependentOptionUsesResolvedParent() {
        AgentFieldResult ok = engine.evaluate(set(), Map.of("name", "ACME", "country", "中国", "province", "广东"));
        assertEquals(11L, ok.longValue("province"));
        AgentFieldResult bad = engine.evaluate(set(), Map.of("name", "ACME", "country", "美国", "province", "广东"));
        assertEquals("INVALID", issue(bad, "province").getReason());
    }

    @Test
    void ambiguousOrUnknownOptionIsInvalid() {
        AgentFieldResult r = engine.evaluate(set(), Map.of("name", "ACME", "country", "中国", "tags", "老客户，重点"));
        AgentFieldIssueVo tags = issue(r, "tags");
        assertEquals("INVALID", tags.getReason());
        assertEquals("重点", tags.getValue());
        AgentFieldResult multi = engine.evaluate(set(), Map.of("name", "ACME", "country", "中国", "tags", "a、老客户"));
        assertEquals(List.of(), multi.getIssues());
        assertEquals(2, multi.get("tags").getOptions().size());
    }

    @Test
    void formatsAreValidated() {
        AgentFieldResult r = engine.evaluate(set(), Map.of("name", "ACME Corp", "country", "中国", "vip", "maybe",
                "startTime", "2026-10-30 9", "amount", "1,000"));
        assertEquals(List.of("name:INVALID", "vip:INVALID", "startTime:INVALID", "amount:INVALID"), keysAndReasons(r));
        AgentFieldResult ok = engine.evaluate(set(), Map.of("name", "ACME", "country", "中国", "vip", "是",
                "startTime", "2026-10-30T09:05", "amount", "12.50"));
        assertTrue(ok.ok());
        assertEquals("true", ok.value("vip"));
        assertEquals("2026-10-30 09:05:00", ok.text("startTime"));
        assertEquals(12, ok.intValue("amount"));
    }

    @Test
    void optionsRequireParent() {
        assertFalse(engine.options(set(), "province", Map.of(), null).isSuccess());
        assertEquals(1, engine.options(set(), "province", Map.of("country", "中国"), "广").getData().size());
        assertFalse(engine.options(set(), "name", null, null).isSuccess());
    }

    private static AgentFieldIssueVo issue(AgentFieldResult r, String key) {
        return r.getIssues().stream().filter(i -> key.equals(i.getKey())).findFirst().orElse(null);
    }

    private static List<String> keysAndReasons(AgentFieldResult r) {
        return r.getIssues().stream().map(i -> i.getKey() + ":" + i.getReason()).toList();
    }
}
