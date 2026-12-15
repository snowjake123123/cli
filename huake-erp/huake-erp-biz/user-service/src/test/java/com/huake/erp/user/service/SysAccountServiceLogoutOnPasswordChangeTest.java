package com.huake.erp.user.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.user.dao.SysAccountMapper;
import com.huake.erp.user.event.AccountPasswordChangedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

/**
 * 账号密码修改后，账号下各用户已登录的网页、APP 退出登录（管理员重置员工密码同样生效）
 *
 * @author kian
 * @since 2026-11-13
 */
class SysAccountServiceLogoutOnPasswordChangeTest {

    @Test
    void loggedInClientsOfEveryUserAreLoggedOut() {
        SysAccountMapper mapper = mock(SysAccountMapper.class);
        when(mapper.getUserIdsByAccountId(100L)).thenReturn(Set.of(1L, 2L));
        I18nConverter converter = mock(I18nConverter.class);
        when(converter.convert(any(), anyString())).thenReturn("您的账户密码已修改，请重新登录");
        SysAccountService service = new SysAccountService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "i18nConverter", converter);

        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            // 用户 1 只在 PC 登录，用户 2 在 PC 与 APP 都登录
            redis.when(() -> RedisUtil.strExistKey(anyString())).thenReturn(false);
            redis.when(() -> RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_PC + 1L)).thenReturn(true);
            redis.when(() -> RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_PC + 2L)).thenReturn(true);
            redis.when(() -> RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_APP + 2L)).thenReturn(true);

            service.onAccountPasswordChanged(new AccountPasswordChangedEvent(this, List.of(100L), "PC"));

            redis.verify(() -> RedisUtil.hashSet(eq(SecCacheKey.ACCOUNT_LOGOUT_PC + 1L), anyMap()), times(1));
            redis.verify(() -> RedisUtil.hashSet(eq(SecCacheKey.ACCOUNT_LOGOUT_PC + 2L), anyMap()), times(1));
            redis.verify(() -> RedisUtil.hashSet(eq(SecCacheKey.ACCOUNT_LOGOUT_APP + 2L), anyMap()), times(1));
            redis.verify(() -> RedisUtil.hashSet(eq(SecCacheKey.ACCOUNT_LOGOUT_APP + 1L), anyMap()), times(0));
        }
    }
}
