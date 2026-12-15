package com.huake.erp.security.agent;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.system.entity.AgentApiToken;
import com.huake.erp.security.dao.AgentApiTokenMapper;
import com.huake.erp.security.exception.AgentAccessException;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserQueryService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 令牌管理范围：按数据权限确定可管理的人员（含本人）；原始指令请求头的解码与截断
 *
 * @author kian
 * @since 2026-11-16
 */
class AgentTeamScopeTest {

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AgentApiToken.class);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    private static SysUser sysUser(long userId, long accountId, String name) {
        SysUser u = new SysUser();
        u.setUserId(userId);
        u.setAccountId(accountId);
        u.setRealName(name);
        return u;
    }

    private static AgentTeamService teamService(Set<Long> scope) {
        SecurityUserInfo me = new SecurityUserInfo();
        me.setUserId(1L);
        me.setAccountId(101L);
        me.setOrgId(9L);
        SecurityUtil.setUser(me);
        SysRoleDataPermissionService permission = mock(SysRoleDataPermissionService.class);
        when(permission.getCurrentUserAuthScopeUser(any(), any())).thenReturn(scope);
        SysUserQueryService query = mock(SysUserQueryService.class);
        when(query.getSysUserByOrgId(9L)).thenReturn(List.of(sysUser(1, 101, "主管"), sysUser(2, 102, "下属甲"), sysUser(3, 103, "其他部门")));
        AgentTeamService service = new AgentTeamService();
        ReflectionTestUtils.setField(service, "dataPermissionService", permission);
        ReflectionTestUtils.setField(service, "sysUserQueryService", query);
        return service;
    }

    @Test
    void scopeFollowsDataPermissionAndIncludesSelf() {
        AgentTeamService service = teamService(Set.of(1L, 2L));
        assertEquals(Set.of(1L, 2L), service.scopeTokenOwners(null).keySet());
        assertEquals(Set.of(1L, 2L), service.scopeUsers().keySet());
    }

    @Test
    void generalManagerSeesWholeOrg() {
        AgentTeamService service = teamService(Set.of(0L));
        assertEquals(Set.of(1L, 2L, 3L), service.scopeTokenOwners(null).keySet());
        // 人员筛选只在范围内生效
        assertEquals(Set.of(3L), service.scopeTokenOwners(List.of(3L, 99L)).keySet());
    }

    @Test
    void revokeOutsideScopeIsRejected() {
        AgentTeamService team = teamService(Set.of(1L, 2L));
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectOne(any())).thenReturn(null);
        AgentTokenService tokenService = new AgentTokenService();
        ReflectionTestUtils.setField(tokenService, "tokenMapper", mapper);
        Map<Long, SysUser> allowed = team.scopeTokenOwners(null);
        try (MockedStatic<RedisUtil> ignored = mockStatic(RedisUtil.class)) {
            assertThrows(AgentAccessException.class, () -> tokenService.revoke(500L, allowed.keySet()));
            assertThrows(AgentAccessException.class, () -> tokenService.revoke(500L, Set.of()));
            verify(mapper, never()).update(any(), any());
        }
    }

    @Test
    void userPromptIsDecodedAndTruncated() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AgentCons.USER_PROMPT_HEADER, URLEncoder.encode("帮我看下 ACME 最近的跟进", StandardCharsets.UTF_8));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertEquals("帮我看下 ACME 最近的跟进", AgentRequestContext.userPrompt());

        MockHttpServletRequest longRequest = new MockHttpServletRequest();
        longRequest.addHeader(AgentCons.USER_PROMPT_HEADER, URLEncoder.encode("询".repeat(400), StandardCharsets.UTF_8));
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(longRequest));
        assertEquals(AgentCons.USER_PROMPT_MAX_LENGTH, AgentRequestContext.userPrompt().length());

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        assertNull(AgentRequestContext.userPrompt());
    }
}
