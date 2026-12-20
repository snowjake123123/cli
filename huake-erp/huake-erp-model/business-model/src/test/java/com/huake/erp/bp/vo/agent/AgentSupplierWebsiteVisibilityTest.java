package com.huake.erp.bp.vo.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 供货商官网字段可见性（GGXM-7458 RQ-13 补充）。
 *
 * <p>列表出口不返回 supplierWebsite；通过可见性校验的详情查询仍返回官网，与其他列表字段互不影响。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
class AgentSupplierWebsiteVisibilityTest {

    private final ObjectMapper json = new ObjectMapper();

    /**
     * 供应商列表响应不含 supplierWebsite，其余字段正常输出。
     */
    @Test
    void listResponseOmitsSupplierWebsite() {
        AgentSupplierListRespVo listItem = new AgentSupplierListRespVo();
        listItem.setSupplierId(1001L);
        listItem.setSupplierCode("SUP-001");
        listItem.setSupplierName("深圳XX电子有限公司");
        listItem.setMainProduct("LED,电源");

        JsonNode node = json.valueToTree(listItem);

        assertFalse(node.has("supplierWebsite"), "供应商列表不得返回官网");
        assertEquals(1001L, node.get("supplierId").asLong());
        assertEquals("SUP-001", node.get("supplierCode").asText());
        assertEquals("深圳XX电子有限公司", node.get("supplierName").asText());
        assertEquals("LED,电源", node.get("mainProduct").asText());
    }

    /**
     * 供应商详情仍返回官网，供有权限的详情查询使用。
     */
    @Test
    void detailResponseKeepsSupplierWebsite() {
        AgentSupplierDetailRespVo detail = new AgentSupplierDetailRespVo();
        detail.setSupplierId(1001L);
        detail.setSupplierWebsite("https://www.example.com");

        JsonNode node = json.valueToTree(detail);

        assertTrue(node.has("supplierWebsite"), "详情应保留官网字段");
        assertEquals("https://www.example.com", node.get("supplierWebsite").asText());
    }
}
