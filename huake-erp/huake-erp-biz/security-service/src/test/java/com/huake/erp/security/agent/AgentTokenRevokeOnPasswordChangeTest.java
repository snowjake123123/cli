package com.huake.erp.security.agent;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.system.entity.AgentApiToken;
import com.huake.erp.security.dao.AgentApiTokenMapper;
import com.huake.erp.user.event.AccountPasswordChangedEvent;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号密码修改后销毁该账号的全部 AI Agent 令牌
 *
 * @author kian
 * @since 2026-11-13
 */
class AgentTokenRevokeOnPasswordChangeTest {

    @BeforeAll
    static void initTableInfo() {
        // Lambda 条件构造器需要实体元数据；单元测试不启动 MyBatis，手动初始化
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AgentApiToken.class);
    }

    private static AgentApiToken token(long id, String hash) {
        AgentApiToken token = new AgentApiToken();
        token.setId(id);
        token.setTokenHash(hash);
        return token;
    }

    private static AgentTokenService service(AgentApiTokenMapper mapper) {
        AgentTokenService service = new AgentTokenService();
        ReflectionTestUtils.setField(service, "tokenMapper", mapper);
        return service;
    }

    @Test
    void revokesAllActiveTokensAndEvictsCache() {
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(token(1L, "h1"), token(2L, "h2")));
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            // 同一账号重复、空值只处理一次
            service(mapper).onAccountPasswordChanged(new AccountPasswordChangedEvent(this, Arrays.asList(100L, null, 100L)));
            verify(mapper, times(1)).update(any(), any());
            redis.verify(() -> RedisUtil.delete(anyString()), times(2));
        }
    }

    @Test
    void cacheIsEvictedAgainAfterCommit() {
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(token(1L, "h1")));
        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            service(mapper).onAccountPasswordChanged(new AccountPasswordChangedEvent(this, List.of(100L)));
            redis.verify(() -> RedisUtil.delete(anyString()), times(1));
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            redis.verify(() -> RedisUtil.delete(anyString()), times(2));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void noActiveTokenDoesNothing() {
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of());
        try (MockedStatic<RedisUtil> ignored = mockStatic(RedisUtil.class)) {
            service(mapper).onAccountPasswordChanged(new AccountPasswordChangedEvent(this, List.of(100L)));
            verify(mapper, never()).update(any(), any());
        }
    }

    @Test
    void revokeFailurePropagatesSoPasswordChangeRollsBack() {
        AgentApiTokenMapper mapper = mock(AgentApiTokenMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(token(1L, "h1")));
        when(mapper.update(any(), any())).thenThrow(new IllegalStateException("db down"));
        try (MockedStatic<RedisUtil> ignored = mockStatic(RedisUtil.class)) {
            AgentTokenService service = service(mapper);
            AccountPasswordChangedEvent event = new AccountPasswordChangedEvent(this, List.of(100L));
            assertThrows(IllegalStateException.class, () -> service.onAccountPasswordChanged(event));
        }
    }
}
