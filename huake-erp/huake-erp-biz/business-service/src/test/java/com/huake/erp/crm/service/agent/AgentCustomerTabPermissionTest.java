package com.huake.erp.crm.service.agent;

import com.huake.erp.crm.entity.CrmCustomerBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 客户全景报价/订单金额的权限码路径（GGXM-7458 RQ-02）。
 *
 * <p>全景组装顺序：{@code detailPermissionCheck} 校验客户可见性 → 报价页签
 * {@code AgentPermissionUtil.has(tabPermission(base, ":quotationRecords"))} → 销售页签
 * {@code has(tabPermission(base, ":salesRecords"))}；只有命中才调用报价/销售查询并回填
 * {@code AgentOrderBriefRespVo.amount}。权限码为空（客户状态未知）时 {@code has(null)} 不成立，
 * 金额字段不会出现在返回中。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class AgentCustomerTabPermissionTest {

    /**
     * 私海客户：复用列表全量权限前缀。
     */
    @Test
    void privateCustomerUsesPrivateAllPrefix() {
        CrmCustomerBase base = base(0);
        assertEquals("crm:private:all:quotationRecords", AgentCustomerService.tabPermission(base, ":quotationRecords"));
        assertEquals("crm:private:all:salesRecords", AgentCustomerService.tabPermission(base, ":salesRecords"));
    }

    /**
     * 公海、静默客户、黑名单分别使用各自前缀，避免借用私海权限看到金额。
     */
    @Test
    void nonPrivateCustomersUseOwnPrefix() {
        assertEquals("crm:openPool:quotationRecords",
                AgentCustomerService.tabPermission(base(1), ":quotationRecords"));
        assertEquals("crm:customerPool:salesRecords",
                AgentCustomerService.tabPermission(base(2), ":salesRecords"));
        assertEquals("crm:blackList:quotationRecords",
                AgentCustomerService.tabPermission(base(3), ":quotationRecords"));
    }

    /**
     * 客户为空或状态无法识别时返回 null，调用方 has(null) 视为无权限，不返回报价/订单金额。
     */
    @Test
    void unknownCustomerStatusHasNoPermissionCode() {
        assertNull(AgentCustomerService.tabPermission(null, ":quotationRecords"));
        assertNull(AgentCustomerService.tabPermission(base(99), ":salesRecords"));
        assertNull(AgentCustomerService.tabPermission(base(null), ":quotationRecords"));
    }

    private static CrmCustomerBase base(Integer status) {
        CrmCustomerBase base = new CrmCustomerBase();
        base.setCustomerStatus(status);
        return base;
    }
}
