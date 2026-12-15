package com.huake.erp.security.service;

import com.huake.erp.security.dao.AgentServiceAuthorizationMapper;
import com.huake.erp.security.model.AgentServiceAccessStatus;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AgentServiceAuthorizationServiceTest {

    private static final Long TENANT_ID = 12L;
    private static final Long ORG_ID = 120L;
    private static final Long USER_ID = 1200L;
    private static final String GROUP_NAME = "AI Agent 服务";

    private AgentServiceAuthorizationMapper mapper;
    private AgentServiceAuthorizationService service;
    private SecurityUserInfo user;

    @BeforeEach
    void setUp() {
        mapper = mock(AgentServiceAuthorizationMapper.class);
        service = new AgentServiceAuthorizationService();
        ReflectionTestUtils.setField(service, "authorizationMapper", mapper);
        ReflectionTestUtils.setField(service, "menuGroupName", GROUP_NAME);

        user = new SecurityUserInfo();
        user.setTenantId(TENANT_ID);
        user.setOrgId(ORG_ID);
        user.setUserId(USER_ID);
    }

    @Test
    void rejectsTenantFirst() {
        AgentServiceAccessStatus status = service.check(user);

        assertFalse(status.getAuthorized());
        assertEquals(AgentServiceAuthorizationService.TENANT_DENIED_MESSAGE, status.getMessage());
    }

    @Test
    void rejectsOrganizationAfterTenantPasses() {
        when(mapper.countTenantAuthorization(TENANT_ID, GROUP_NAME)).thenReturn(1);

        AgentServiceAccessStatus status = service.check(user);

        assertTrue(status.getTenantAuthorized());
        assertFalse(status.getOrganizationAuthorized());
        assertEquals(AgentServiceAuthorizationService.ORGANIZATION_DENIED_MESSAGE, status.getMessage());
    }

    @Test
    void rejectsUserAfterTenantAndOrganizationPass() {
        when(mapper.countTenantAuthorization(TENANT_ID, GROUP_NAME)).thenReturn(1);
        when(mapper.countOrganizationAuthorization(TENANT_ID, ORG_ID, GROUP_NAME)).thenReturn(1);

        AgentServiceAccessStatus status = service.check(user);

        assertTrue(status.getOrganizationAuthorized());
        assertFalse(status.getUserAuthorized());
        assertEquals(AgentServiceAuthorizationService.USER_DENIED_MESSAGE, status.getMessage());
    }

    @Test
    void authorizesWhenAllThreeLevelsPass() {
        when(mapper.countTenantAuthorization(TENANT_ID, GROUP_NAME)).thenReturn(1);
        when(mapper.countOrganizationAuthorization(TENANT_ID, ORG_ID, GROUP_NAME)).thenReturn(1);
        when(mapper.countUserAuthorization(TENANT_ID, ORG_ID, USER_ID, GROUP_NAME)).thenReturn(1);

        AgentServiceAccessStatus status = service.check(user);

        assertTrue(status.getAuthorized());
        assertEquals("", status.getMessage());
    }
}
