package com.huake.erp.crm.vo.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 合并检索（团队 + 公海）结果结构（GGXM-7458 RQ-09）。
 *
 * <p>{@code customer search} 拆成 {@code team} 与 {@code pool} 两个结果集：团队条目保持客户列表原结构，
 * 公海条目只有 5 个公开字段（customerId + 公司名/国家/行业/官网），官网照旧清洗。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
class AgentCustomerSearchSplitTest {

    /** 公海条目允许出现的键 */
    private static final Set<String> POOL_KEYS =
            new TreeSet<>(List.of("customerId", "customerName", "countryName", "industries", "website"));

    private final ObjectMapper json = new ObjectMapper();

    /**
     * 混合结果：公海条目只有 5 个键，团队条目保留编号/成交状态/等级等原字段。
     */
    @Test
    void mixedResultKeepsTeamFieldsAndTrimsPoolFields() {
        JsonNode node = json.valueToTree(mixedResult());

        assertTrue(node.has("team"));
        assertTrue(node.has("pool"));
        assertEquals(3, node.get("total").asInt());
        assertEquals(1, node.get("teamTotal").asInt());
        assertEquals(2, node.get("poolTotal").asInt());
        assertEquals(1, node.get("pageNum").asInt());
        assertEquals(20, node.get("pageSize").asInt());

        JsonNode team = node.get("team").get(0);
        for (String key : List.of("customerId", "customerCode", "customerName", "customerShortName", "dealStatus",
                "traceStatusName", "customerLevel", "customerTypeName", "countryName", "poolStatus", "contactTime")) {
            assertTrue(team.has(key), "团队条目应保留 " + key);
        }
        assertEquals("C1001", team.get("customerCode").asText());

        JsonNode pool = node.get("pool").get(0);
        assertEquals(POOL_KEYS, keysOf(pool));
        assertEquals(2001L, pool.get("customerId").asLong());
        assertEquals("麦德龙", pool.get("customerName").asText());
        for (String forbidden : List.of("customerCode", "dealStatus", "dealStatusName", "traceStatusName",
                "customerLevel", "contactTime", "customerShortName", "poolStatus")) {
            assertFalse(pool.has(forbidden), "公海条目不应返回 " + forbidden);
        }
    }

    /**
     * 公海条目官网清洗仍生效（与公海列表、客户详情同一 URL 规则）。
     */
    @Test
    void poolItemWebsiteIsSanitized() {
        JsonNode node = json.valueToTree(mixedResult());
        JsonNode pool = node.get("pool").get(0);
        assertEquals("https://www.metro.de/about?id=3", pool.get("website").asText());
        assertFalse(pool.get("website").asText().contains("email"));
    }

    /**
     * 纯公海搜索：team 为空数组，pool 正常返回，分页字段齐备。
     */
    @Test
    void poolOnlySearchHasEmptyTeam() {
        AgentCustomerSearchRespVo result = mixedResult();
        result.getTeam().clear();
        result.setTeamTotal(0);
        result.setTotal(result.getPoolTotal());

        JsonNode node = json.valueToTree(result);

        assertEquals(0, node.get("team").size());
        assertTrue(node.has("team"));
        assertEquals(2, node.get("pool").size());
        assertEquals(2, node.get("total").asInt());
    }

    /**
     * 纯团队搜索：pool 为空数组，team 条目字段不变。
     */
    @Test
    void teamOnlySearchHasEmptyPool() {
        AgentCustomerSearchRespVo result = mixedResult();
        result.getPool().clear();
        result.setPoolTotal(0);
        result.setTotal(result.getTeamTotal());

        JsonNode node = json.valueToTree(result);

        assertTrue(node.has("pool"));
        assertEquals(0, node.get("pool").size());
        assertEquals(1, node.get("team").size());
        assertTrue(node.get("team").get(0).has("customerCode"));
        assertEquals(1, node.get("total").asInt());
    }

    private static AgentCustomerSearchRespVo mixedResult() {
        AgentCustomerListRespVo team = new AgentCustomerListRespVo();
        team.setCustomerId(1001L);
        team.setCustomerCode("C1001");
        team.setCustomerName("ACME 上海");
        team.setCustomerShortName("ACME");
        team.setDealStatus("1");
        team.setDealStatusName("已成交");
        team.setTraceStatusName("已联系");
        team.setCustomerLevel(3);
        team.setCustomerTypeName("经销商");
        team.setCountryName("中国");
        team.setChargeUserNames("张经理");
        team.setPoolStatus("私海");
        team.setContactTime("2026-12-01");

        AgentCustomerPoolListRespVo poolFirst = new AgentCustomerPoolListRespVo();
        poolFirst.setCustomerId(2001L);
        poolFirst.setCustomerName("麦德龙");
        poolFirst.setCountryName("德国");
        poolFirst.setIndustries(List.of("零售", "批发"));
        poolFirst.setWebsite("https://www.metro.de/about?email=a@metro.de&id=3");

        AgentCustomerPoolListRespVo poolSecond = new AgentCustomerPoolListRespVo();
        poolSecond.setCustomerId(2002L);
        poolSecond.setCustomerName("麦德龙中国");

        AgentCustomerSearchRespVo result = new AgentCustomerSearchRespVo();
        result.getTeam().add(team);
        result.getPool().add(poolFirst);
        result.getPool().add(poolSecond);
        result.setTeamTotal(1);
        result.setPoolTotal(2);
        result.setTotal(3);
        result.setPageNum(1);
        result.setPageSize(20);
        result.setHasMore(false);
        return result;
    }

    private static Set<String> keysOf(JsonNode node) {
        Set<String> keys = new TreeSet<>();
        node.fieldNames().forEachRemaining(keys::add);
        return keys;
    }
}
