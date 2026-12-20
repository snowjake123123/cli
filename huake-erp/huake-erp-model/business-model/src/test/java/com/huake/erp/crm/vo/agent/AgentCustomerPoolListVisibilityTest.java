package com.huake.erp.crm.vo.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.model.base.agent.desens.AgentMask;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公海客户列表字段范围（GGXM-7458 RQ-09）。
 *
 * <p>公海列表只返回 4 个展示字段（公司名/国家/行业/官网）与定位键 {@code customerId}；客户编号、成交状态、
 * 跟进状态、客户等级、最近联系时间、简称、分管人等一律不出现。私海列表 VO 保持不变。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
class AgentCustomerPoolListVisibilityTest {

    /** 公海列表允许出现的键：4 个展示字段 + 技术定位键 */
    private static final Set<String> ALLOWED_KEYS =
            new TreeSet<>(List.of("customerId", "customerName", "countryName", "industries", "website"));

    private final ObjectMapper json = new ObjectMapper();

    /**
     * 公海列表项只序列化 5 个键。
     */
    @Test
    void poolListItemOnlyHasPublicKeys() {
        AgentCustomerPoolListRespVo item = new AgentCustomerPoolListRespVo();
        item.setCustomerId(1001L);
        item.setCustomerName("麦德龙");
        item.setCountryName("德国");
        item.setIndustries(List.of("零售", "批发"));
        item.setWebsite("https://www.metro.de/about");

        JsonNode node = json.valueToTree(item);

        assertEquals(ALLOWED_KEYS, keysOf(node));
        assertEquals(1001L, node.get("customerId").asLong());
        assertEquals("麦德龙", node.get("customerName").asText());
        assertEquals("德国", node.get("countryName").asText());
        assertEquals(2, node.get("industries").size());
        assertEquals("https://www.metro.de/about", node.get("website").asText());
        for (String forbidden : List.of("customerCode", "dealStatus", "dealStatusName", "traceStatusName",
                "customerLevel", "contactTime", "customerShortName", "poolStatus", "chargeUserNames",
                "customerTypeName")) {
            assertFalse(node.has(forbidden), "公海列表不应返回 " + forbidden);
        }
    }

    /**
     * 官网为空时键仍然保留（Jackson 全局按 ALWAYS 输出），键集合不因数据缺失而变化。
     */
    @Test
    void poolListItemKeysStayStableWhenFieldsAreNull() {
        AgentCustomerPoolListRespVo item = new AgentCustomerPoolListRespVo();
        item.setCustomerId(1002L);

        JsonNode node = json.valueToTree(item);

        assertEquals(ALLOWED_KEYS, keysOf(node));
    }

    /**
     * 官网继续走统一 URL 清洗注解，公海列表与详情口径一致。
     */
    @Test
    void websiteKeepsUrlMaskAnnotation() throws NoSuchFieldException {
        Field field = AgentCustomerPoolListRespVo.class.getDeclaredField("website");
        AgentMask mask = field.getAnnotation(AgentMask.class);
        assertNotNull(mask, "官网必须带 URL 清洗注解");
        assertEquals(AgentSensitiveType.URL, mask.value());
    }

    /**
     * 官网序列化时按 URL 规则清洗：保留公开部分，去掉携带个人信息的查询参数。
     */
    @Test
    void websiteIsSanitizedOnSerialization() {
        AgentCustomerPoolListRespVo item = new AgentCustomerPoolListRespVo();
        item.setCustomerId(1003L);
        item.setWebsite("https://www.metro.de/about?email=a@metro.de&id=3");

        JsonNode node = json.valueToTree(item);

        assertEquals("https://www.metro.de/about?id=3", node.get("website").asText());
    }

    /**
     * 私海列表 VO 字段不变，公海收紧不影响私海列表。
     */
    @Test
    void privateListVoIsUntouched() {
        JsonNode node = json.valueToTree(new AgentCustomerListRespVo());
        for (String key : List.of("customerId", "customerCode", "customerName", "customerShortName", "dealStatus",
                "traceStatusName", "customerLevel", "customerTypeName", "countryName", "poolStatus", "contactTime")) {
            assertTrue(node.has(key), "私海列表应保留 " + key);
        }
    }

    private static Set<String> keysOf(JsonNode node) {
        Set<String> keys = new TreeSet<>();
        node.fieldNames().forEachRemaining(keys::add);
        return keys;
    }
}
