package com.huake.erp.common.tools.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.exception.BearerTokenException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationServiceException;

import javax.servlet.http.HttpServletRequest;
import java.util.Iterator;

import static com.huake.erp.model.base.constants.SecurityCons.AUTHORIZATION;
import static com.huake.erp.model.base.constants.SecurityCons.TOKEN_PREFIX;

/**
 * Jwt 工具类
 *
 * @author Liuzy
 * @since 2022-11-18
 */
@Slf4j
public final class HuakeTokenUtil {
    private HuakeTokenUtil() {

    }

    /**
     * 根据HttpRequest 获取 token
     *
     * @param request HttpRequest
     * @return jwt token
     */
    public static String getToken(HttpServletRequest request) {
        Iterator<String> itr = request.getHeaderNames().asIterator();
        boolean hasAuth = false;
        while (itr.hasNext()) {
            if (AUTHORIZATION.equalsIgnoreCase(itr.next())) {
                hasAuth = true;
                break;
            }
        }
        if (!hasAuth) {
            throw new AuthenticationServiceException("请求头中不包含" + AUTHORIZATION);
        }
        String header = request.getHeader(AUTHORIZATION);
        if (CharSequenceUtil.isNotBlank(header) && !CharSequenceUtil.startWith(header, TOKEN_PREFIX)) {
            throw new BearerTokenException("认证类型不被支持", HttpStatus.UNAUTHORIZED.value());
        }
        String token = CharSequenceUtil.removePrefix(header, TOKEN_PREFIX);
        if (CharSequenceUtil.isBlank(token)) {
            throw new BearerTokenException("token不能为空", HttpStatus.UNAUTHORIZED.value());
        }
        return token;
    }
}
