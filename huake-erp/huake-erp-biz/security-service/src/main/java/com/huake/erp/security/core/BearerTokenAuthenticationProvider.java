package com.huake.erp.security.core;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenAuthenticationToken;

/**
 * Bearer Token 认证方式
 *
 * @author Liuzy
 * @since 2023-06-19
 */
public class BearerTokenAuthenticationProvider implements AuthenticationProvider {

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        BearerTokenAuthenticationToken bearerToken = (BearerTokenAuthenticationToken) authentication;
        String token = bearerToken.getToken();
        SecurityUserInfo securityUserInfo = RedisUtil.strGet(SecCacheKey.ACCESS_USER + token);
        return new UsernamePasswordAuthenticationToken(
                securityUserInfo,
                securityUserInfo.getPassword(),
                securityUserInfo.getAuthorities()
        );
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return authentication.isNestmateOf(BearerTokenAuthenticationToken.class);
    }
}
