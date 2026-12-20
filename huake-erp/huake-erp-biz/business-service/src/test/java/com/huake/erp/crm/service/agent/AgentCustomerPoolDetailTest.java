package com.huake.erp.crm.service.agent;

import com.huake.erp.crm.vo.agent.AgentCustomerDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerRespBaseVo;
import com.huake.erp.crm.vo.resp.CrmCustomerVo;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公海客户详情只回填公开字段白名单（GGXM-7458 RQ-09）。
 *
 * <p>{@code customer get} 对公海客户走 {@code AgentCustomerService.poolPublicDetail}：只填客户 ID、
 * 公司名、国家/地区、主营行业与官网，其余字段（编号、电话、地址、备注、关注产品、联系人、金额等）
 * 保持为空，不返回联系方式与业务记录。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
class AgentCustomerPoolDetailTest {

    /**
     * 公海详情：白名单字段有值，其余字段全部为空。
     */
    @Test
    void poolDetailOnlyFillsPublicFields() throws IllegalAccessException {
        AgentCustomerDetailRespVo vo = AgentCustomerService.poolPublicDetail(source());

        assertEquals(1001L, vo.getCustomerId());
        assertEquals("麦德龙", vo.getCustomerName());
        assertEquals("德国", vo.getCountryName());
        assertEquals(List.of("零售", "批发"), vo.getIndustries());
        assertEquals("https://www.metro.de/about", vo.getWebsite());

        for (Field field : AgentCustomerDetailRespVo.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                continue;
            }
            field.setAccessible(true);
            if (AgentCustomerPoolScope.PUBLIC_FIELDS.contains(field.getName())) {
                continue;
            }
            assertNull(field.get(vo), "公海详情不应返回字段：" + field.getName());
        }
    }

    /**
     * 源数据为空时不抛异常，返回空详情。
     */
    @Test
    void nullSourceReturnsEmptyDetail() {
        AgentCustomerDetailRespVo vo = AgentCustomerService.poolPublicDetail(null);
        assertNull(vo.getCustomerId());
        assertNull(vo.getCustomerName());
        assertTrue(vo.getIndustries() == null);
    }

    private static CrmCustomerVo source() {
        CrmCustomerRespBaseVo base = new CrmCustomerRespBaseVo();
        base.setCustomerId(1001L);
        base.setCustomerName("麦德龙");
        base.setCustomerCode("C1001");
        base.setCustomerStatus(1);

        CrmCustomerDetailRespVo detail = new CrmCustomerDetailRespVo();
        detail.setCountryName("德国");
        detail.setIndustryNames(List.of("零售", "批发"));
        detail.setWebsite("https://www.metro.de/about");
        detail.setTelephone("+49 30 5550178");
        detail.setBusinessAddress("上海市浦东新区世纪大道1号");
        detail.setRemarks("客户备注 13800138000");

        CrmCustomerVo source = new CrmCustomerVo();
        source.setCrmCustomerBase(base);
        source.setCrmCustomerDetail(detail);
        return source;
    }
}
