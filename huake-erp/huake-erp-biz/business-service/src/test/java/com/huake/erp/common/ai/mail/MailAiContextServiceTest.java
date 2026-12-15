package com.huake.erp.common.ai.mail;

import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.common.service.BusinessMailAddressTipService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.vo.BusinessMailTipAddressResultVo;
import com.huake.erp.common.vo.BusinessTipArchiveRespVo;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 智能建议依据：权限过滤（R-17）、退回本人邮箱（R-18）、被回复邮件必带（R-21）
 *
 * @author ai
 * @since 2026-11-16
 */
class MailAiContextServiceTest {

    private static final String ADDR = "tom@bright.com";

    private final BusinessMailAddressTipService tip = mock(BusinessMailAddressTipService.class);
    private final CrmCustomerBaseService customer = mock(CrmCustomerBaseService.class);
    private final BpSupplierArchivesService supplier = mock(BpSupplierArchivesService.class);
    private final SysParamSettingService param = mock(SysParamSettingService.class);
    private final MailAiContextMapper mapper = mock(MailAiContextMapper.class);
    private final MailAiContextService service = new MailAiContextService(tip, customer, supplier,
            mock(BpCarrierArchivesService.class), mock(BpDealingsArchivesService.class), param, mapper);

    @BeforeEach
    void setUp() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 10L, 100L));
        BusinessMailTipAddressResultVo r = new BusinessMailTipAddressResultVo();
        r.setMail(ADDR);
        r.setArchiveList(new ArrayList<>(List.of(archive(1L, 3, 0, "无权客户"), archive(2L, 3, 1, "公海客户"),
                archive(3L, 0, null, "宁波光电"))));
        when(tip.getMailTipAddress(any())).thenReturn(List.of(r));
        when(customer.detailPermissionCheck(eq(1L), any(), any())).thenReturn(BaseResult.ofFail(-1, "无权限"));
        when(customer.detailPermissionCheck(eq(2L), any(), any())).thenReturn(BaseResult.ofSuccess());
        when(supplier.detailPermissionCheck(eq(3L), any(), any())).thenReturn(BaseResult.ofSuccess());
        // 往来封数只数到参考封数上限 100
        when(mapper.countUpTo(any(), eq(100))).thenReturn(46);
        when(mapper.listMailIds(any())).thenReturn(List.of(9L, 8L));
    }

    @AfterEach
    void tearDown() {
        SecurityUtil.clearUser();
    }

    @Test
    void filtersArchivesByPermissionAndOpenPoolParam() {
        when(param.getBooleanValue(SysParamKeyEnum.IS_ENABLE_OPEN_CRM_MAIL_FOLLOW, 10L)).thenReturn(false);
        MailAiContextRespVo resp = service.context(req("Tom <tom@bright.com>", 0));
        assertEquals("archive", resp.getMode());
        assertEquals(1, resp.getOptions().size());
        assertEquals("supplier", resp.getSelected().getType());
        assertEquals(46, resp.getMailCount());
        assertNull(resp.getMailIds());

        when(param.getBooleanValue(SysParamKeyEnum.IS_ENABLE_OPEN_CRM_MAIL_FOLLOW, 10L)).thenReturn(true);
        MailAiContextReqVo picked = req(ADDR, 0);
        picked.setArchiveType("supplier");
        picked.setArchiveId(3L);
        resp = service.context(picked);
        assertEquals(List.of(2L, 3L), resp.getOptions().stream().map(MailAiContextRespVo.Option::getId).toList());
        assertEquals(3L, resp.getSelected().getId());

        // 选了不在可看列表里的档案 → 退回默认第一个
        picked.setArchiveType("customer");
        picked.setArchiveId(1L);
        assertEquals(2L, service.context(picked).getSelected().getId());
    }

    @Test
    void fallsBackToOwnMailboxAndAppendsReplyMail() {
        when(supplier.detailPermissionCheck(anyLong(), any(), any())).thenReturn(BaseResult.ofFail(-1, "无权限"));
        when(customer.detailPermissionCheck(anyLong(), any(), any())).thenReturn(BaseResult.ofFail(-1, "无权限"));
        when(mapper.resolveReplyMail(any(), eq(77L))).thenReturn(5L);
        MailAiContextReqVo req = req(ADDR, 7);
        req.setReplyMailId(77L);
        MailAiContextRespVo resp = service.context(req);
        assertEquals("own", resp.getMode());
        assertEquals(List.of(9L, 8L, 5L), resp.getMailIds());
        assertEquals(5L, resp.getReplyMailId());
        ArgumentCaptor<MailAiContextMapper.MailQuery> q = ArgumentCaptor.forClass(MailAiContextMapper.MailQuery.class);
        verify(mapper).listMailIds(q.capture());
        assertEquals("own", q.getValue().getScope());
        assertEquals(1L, q.getValue().getTenantId());
        assertEquals(10L, q.getValue().getOrgId());
        assertEquals(30, q.getValue().getLimit());
        assertEquals(100L, q.getValue().getUserId());
    }

    @Test
    void normalizesAddress() {
        assertEquals(ADDR, MailAiContextService.normalize(" \"Tom\" <tom@bright.com> "));
        assertNull(MailAiContextService.normalize("not-an-address"));
        assertEquals("none", service.context(req(" ", 30)).getMode());
    }

    @Test
    void rejectsIncompleteInternalPrincipal() {
        SecurityUtil.clearUser();
        com.huake.erp.model.base.vo.SecurityCurrentUser current = new com.huake.erp.model.base.vo.SecurityCurrentUser();
        current.setTenantId(1L);
        current.setOrgId(10L);
        current.setUserId(100L);
        current.setRealName("Tom");
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(current, null, List.of()));
        assertEquals("none", service.context(req(ADDR, 0)).getMode());
    }

    @Test
    void rejectsAdminsMissingOrganizationAndMismatchedTenant() {
        SecurityUserInfo admin = SecurityUserInfo.build(1L, 10L, 100L);
        admin.setIsTenantAdmin(true);
        SecurityUtil.setUser(admin);
        assertEquals("none", service.context(req(ADDR, 10)).getMode());
        SecurityUtil.setUser(SecurityUserInfo.build(1L, null, 100L));
        assertEquals("none", service.context(req(ADDR, 10)).getMode());
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 10L, 100L));
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(2L, 10L, 100L));
        assertEquals("none", service.context(req(ADDR, 10)).getMode());
    }

    private static MailAiContextReqVo req(String address, int limit) {
        MailAiContextReqVo req = new MailAiContextReqVo();
        req.setAddress(address);
        req.setLimit(limit);
        return req;
    }

    private static BusinessTipArchiveRespVo archive(Long id, int type, Integer position, String name) {
        BusinessTipArchiveRespVo a = new BusinessTipArchiveRespVo();
        a.setId(id);
        a.setOrgId(10L);
        a.setType(type);
        a.setCustomerPosition(position);
        a.setName(name);
        return a;
    }
}
