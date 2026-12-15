package com.huake.erp.security.agent;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.system.entity.AgentApiToken;
import com.huake.erp.security.dao.AgentApiTokenMapper;
import com.huake.erp.security.exception.AgentAccessException;
import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.user.event.UserDisabledEvent;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysAccountOrgStatusVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 令牌属于“租户 + 组织 + 用户”：只能在所属组织使用；组织禁用用户只销毁该用户在该组织的令牌
 *
 * @author kian
 * @since 2026-11-17
 */
class AgentTokenOrgScopeTest {

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AgentApiToken.class);
    }

    private static AgentApiToken token(long id, long orgId) {
        AgentApiToken token = new AgentApiToken();
        token.setId(id);
        token.setAccountId(100L);
        token.setOrgId(orgId);
        token.setUserId(10L);
        token.setTokenHash("h" + id);
        token.setStatus(1);
        return token;
    }

    private static AgentTokenService service(AgentApiTokenMapper mapper) {
        AgentTokenService service = new AgentTokenService();
        ReflectionTestUtils.setField(service, "tokenMapper", mapper);
        return service;
    }

    @Test
    void tokenOfAnotherOrgIsRejected() {
        String apiKey = AgentCons.TOKEN_PREFIX + "abc";
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strGet(AgentCons.CACHE_TOKEN + SecureUtil.sha256(apiKey))).thenReturn(token(1L, 7L));
            AgentAccessException e = assertThrows(AgentAccessException.class,
                    () -> service(mock(AgentApiTokenMapper.class)).authenticate(apiKey, 8L, "127.0.0.1", 1));
            assertEquals(AgentErrorCode.TOKEN_ORG_MISMATCH.getCode(), e.getErrorCode().getCode());
        }
    }

    @Test
    void cachedTokenWithoutOrgIsReloaded() {
        String apiKey = AgentCons.TOKEN_PREFIX + "abc";
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectOne(any())).thenReturn(token(1L, 7L));
        AgentApiToken legacy = token(1L, 7L);
        legacy.setOrgId(null);
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strGet(anyString())).thenReturn(legacy);
            AgentAccessException e = assertThrows(AgentAccessException.class,
                    () -> service(mapper).authenticate(apiKey, 8L, "127.0.0.1", 1));
            // 重新加载到组织 7 的令牌后，按组织不一致拒绝，而不是放行
            assertEquals(AgentErrorCode.TOKEN_ORG_MISMATCH.getCode(), e.getErrorCode().getCode());
            verify(mapper).selectOne(any());
        }
    }

    @Test
    void disablingUserRevokesOnlyThatOrgUsersTokens() {
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(token(1L, 7L)));
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            service(mapper).onUserDisabled(new UserDisabledEvent(this, Arrays.asList(10L, null, 10L)));
            @SuppressWarnings("unchecked")
            ArgumentCaptor<LambdaUpdateWrapper<AgentApiToken>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
            verify(mapper, times(1)).update(any(), captor.capture());
            String sql = captor.getValue().getSqlSegment();
            assertTrue(sql.contains("user_id"), sql);
            assertTrue(!sql.contains("account_id"), sql);
            redis.verify(() -> RedisUtil.delete(anyString()), times(1));
        }
    }

    // 用户被移出组织（或换成该组织的另一个用户）：令牌按所属用户判断，销毁并拒绝，不会落到同组织的新用户身上
    @Test
    void removedUserTokenIsRevoked() {
        String apiKey = AgentCons.TOKEN_PREFIX + "abc";
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(token(1L, 7L)));
        AgentTokenService service = service(mapper);
        AgentRateLimiter limiter = mock(AgentRateLimiter.class);
        when(limiter.acquireAccount(anyLong(), anyInt())).thenReturn(0L);
        SysUserQueryService query = mock(SysUserQueryService.class);
        SysAccountOrgStatusVo another = new SysAccountOrgStatusVo();
        another.setUserId(99L);
        another.setOrgId(7L);
        another.setUserStatus(0);
        when(query.listAccountOrgStatus(100L)).thenReturn(List.of(another));
        ReflectionTestUtils.setField(service, "rateLimiter", limiter);
        ReflectionTestUtils.setField(service, "sysUserQueryService", query);
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strGet(AgentCons.CACHE_TOKEN + SecureUtil.sha256(apiKey))).thenReturn(token(1L, 7L));
            AgentAccessException e = assertThrows(AgentAccessException.class, () -> service.authenticate(apiKey, 7L, "127.0.0.1", 1));
            assertEquals(AgentErrorCode.TOKEN_AUTO_REVOKED.getCode(), e.getErrorCode().getCode());
            @SuppressWarnings("unchecked")
            ArgumentCaptor<LambdaUpdateWrapper<AgentApiToken>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
            verify(mapper).update(any(), captor.capture());
            assertTrue(captor.getValue().getSqlSegment().contains("user_id"));
        }
    }
}
