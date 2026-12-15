package com.huake.erp.agent.field;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 解析结果的联动校验辅助方法与字段输入合并
 *
 * @author kian
 * @since 2026-10-30
 */
class AgentFieldResultTest {

    private final AgentFieldEngine engine = new AgentFieldEngine(null);

    private static AgentFieldSet set() {
        AgentOptionSource sex = AgentOptionSources.of("性别", r -> List.of(new AgentOption("2", "未知", null)));
        return new AgentFieldSet("test.create", null, List.of(
                AgentFieldDef.text("contactName", "联系人姓名", 50).required(),
                AgentFieldDef.option("contactSex", "性别", sex).required().defaultValue("2"),
                AgentFieldDef.number("day", "付款日"),
                AgentFieldDef.number("days", "账期")));
    }

    @Test
    void dropRemovesOptionalGroupWhenOnlyDefaultsWereFilled() {
        AgentFieldResult r = engine.evaluate(set(), Map.of());
        assertFalse(r.provided("contact"));
        r.drop("contact");
        assertTrue(r.ok());
        assertTrue(r.getDefaults().isEmpty());
        assertFalse(r.has("contactSex"));
    }

    @Test
    void requireWhenAndRange() {
        AgentFieldResult r = engine.evaluate(set(), Map.of("contactName", "张三", "day", "32", "days", "30"));
        r.requireWhen("day", true, "付款条件为指定日期");
        r.requireWhen("days", false, "付款条件为按账期");
        r.range("day", BigDecimal.ONE, new BigDecimal("31"), true);
        assertEquals(List.of("days:INVALID", "day:INVALID"),
                r.getIssues().stream().map(i -> i.getKey() + ":" + i.getReason()).toList());
        AgentFieldResult missing = engine.evaluate(set(), Map.of("contactName", "张三"));
        missing.requireWhen("day", true, "付款条件为指定日期");
        assertEquals("MISSING", missing.getIssues().get(0).getReason());
        assertEquals("付款日", missing.getIssues().get(0).getLabel());
    }

    @Test
    void inputSkipsBlankAndFieldsOverride() {
        Map<String, String> input = new AgentFieldInput().put("a", "1").put("b", " ").put("c", null).put("d", 5)
                .with(Map.of("a", "2"));
        assertEquals(Map.of("a", "2", "d", "5"), input);
    }
}
