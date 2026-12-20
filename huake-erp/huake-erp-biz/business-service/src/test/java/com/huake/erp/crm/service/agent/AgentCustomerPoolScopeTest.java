package com.huake.erp.crm.service.agent;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公海口径：关键词长度与可见字段白名单（GGXM-7458 RQ-09）。
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
class AgentCustomerPoolScopeTest {

    /**
     * 公海判定只看客户状态：1 为公海（CustomerStatusEnum.PUBLIC），其余（私海 0、静默 2、黑名单 3、回收站 -1）都不是。
     */
    @Test
    void onlyStatusOneIsOpenPool() {
        assertTrue(AgentCustomerPoolScope.isOpenPool(1));
        assertFalse(AgentCustomerPoolScope.isOpenPool(0));
        assertFalse(AgentCustomerPoolScope.isOpenPool(2));
        assertFalse(AgentCustomerPoolScope.isOpenPool(3));
        assertFalse(AgentCustomerPoolScope.isOpenPool(-1));
        assertFalse(AgentCustomerPoolScope.isOpenPool(null));
    }

    /**
     * 关键词：空、空白、1 个字符拒绝；2 个及以上（前后空白忽略）通过。
     */
    @Test
    void keywordNeedsAtLeastTwoCharacters() {
        assertNotNull(AgentCustomerPoolScope.keywordProblem(null));
        assertNotNull(AgentCustomerPoolScope.keywordProblem(""));
        assertNotNull(AgentCustomerPoolScope.keywordProblem("   "));
        assertNotNull(AgentCustomerPoolScope.keywordProblem("麦"));
        assertNotNull(AgentCustomerPoolScope.keywordProblem(" 麦 "));
        assertNull(AgentCustomerPoolScope.keywordProblem("麦德"));
        assertNull(AgentCustomerPoolScope.keywordProblem(" 麦德龙 "));
        assertNull(AgentCustomerPoolScope.keywordProblem("ACME"));
    }

    /**
     * 提示文案不拼接用户输入的关键词，避免把敏感值带进错误信息。
     */
    @Test
    void keywordProblemDoesNotEchoInput() {
        String problem = AgentCustomerPoolScope.keywordProblem("张");
        assertNotNull(problem);
        assertFalse(problem.contains("张"));
        assertTrue(problem.contains(String.valueOf(AgentCustomerPoolScope.KEYWORD_MIN_LENGTH)));
    }

    /**
     * 公海可见字段白名单：只有定位 ID、公司名、国家/地区、主营行业、官网。
     */
    @Test
    void publicFieldsAreWhitelisted() {
        assertEquals(List.of("customerId", "customerName", "countryName", "industries", "website"),
                AgentCustomerPoolScope.PUBLIC_FIELDS);
        List<String> forbidden = List.of("contacts", "contactCount", "telephone", "commonMail", "businessAddress",
                "remarks", "focusProduct", "followUps", "quotations", "orders", "amount", "chargeUserNames");
        for (String field : forbidden) {
            assertFalse(AgentCustomerPoolScope.PUBLIC_FIELDS.contains(field), "白名单不应包含 " + field);
        }
    }
}
