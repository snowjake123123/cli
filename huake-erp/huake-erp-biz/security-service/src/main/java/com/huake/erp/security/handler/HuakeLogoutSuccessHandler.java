package com.huake.erp.security.handler;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.common.tools.util.HuakeTokenUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.property.AuthProperty;
import com.huake.erp.user.util.OnlineUserUtil;
import com.huake.erp.user.service.SysUserClientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


/**
 * 退出成功后执行
 *
 * @author Liuzy
 * @since 2023-07-04
 */
@Slf4j
@Component
public class HuakeLogoutSuccessHandler implements LogoutSuccessHandler {

    @Resource
    private AuthProperty authProperty;

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse
            response, Authentication authentication) throws IOException {
        SecurityUserInfo securityUserInfo = SecurityUtil.getUser(request);
        String clientType = ClientTypeUtil.getClientType(request);
        if (null != securityUserInfo) {
            Long currentUserId = securityUserInfo.getUserId();
            Long accountId = securityUserInfo.getAccountId();
            String accessToken = HuakeTokenUtil.getToken(request);
            //登出后原登录人的id移出登入人集合
            String originalUserToken = "";
            SecurityUserInfo originalUser = securityUserInfo.getOriginalUser();
            if (Objects.nonNull(originalUser) && Objects.nonNull(originalUser.getUserId())) {
                originalUserToken = RedisUtil.strGet(SecCacheKey.ORIGINAL_ACCESS_USER + originalUser.getUserId());
                //正常退出删除用户在线redis缓存
                OnlineUserUtil.delete(securityUserInfo.getTenantId(), accountId, ClientTypeEnum.valueOf(clientType));
            }
            // 需要remove的key集合
            List<String> delKeys = new ArrayList<>();
            delKeys.add(SecCacheKey.ORIGINAL_ACCESS_TOKEN + accessToken);
            delKeys.add(SecCacheKey.ACCESS_TOKEN_RENEWAL + accessToken);
            if (CharSequenceUtil.equals(clientType, ClientTypeEnum.web.name())) {
                if (Objects.nonNull(originalUser) && Objects.nonNull(originalUser.getAccountId())) {
                    delKeys.add(SecCacheKey.ORIGINAL_ACCESS_USER + originalUser.getAccountId());
                    RedisUtil.hashDelByKeyAndHashKey(SecCacheKey.DUPLICATE_LOGIN + currentUserId, accessToken);
                    delKeys.add(SecCacheKey.ACCESS_TOKEN_RENEWAL + originalUser.getAccessToken());
                }
                delKeys.add(SecCacheKey.ACCOUNT_TO_ACCESS_PC + currentUserId);
                delKeys.add(SecCacheKey.ACCOUNT_LOGOUT_PC + currentUserId);
            } else {
                delKeys.add(SecCacheKey.ACCOUNT_TO_ACCESS_APP + currentUserId);
                delKeys.add(SecCacheKey.ACCOUNT_LOGOUT_APP + currentUserId);
            }
            delKeys.add(SecCacheKey.ACCESS_USER + accessToken);
            delKeys.add(SecCacheKey.SIMPLE_USER + accessToken);
            RedisUtil.hashDelByKeyAndHashKey(SecCacheKey.DUPLICATE_LOGIN + currentUserId, accessToken);
            RedisUtil.strDelByKeys(delKeys);
            // 删除当前登陆人对应租户的clientId
            if (CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())) {
                String clientId = request.getHeader("ClientId");
                if (CharSequenceUtil.isNotBlank(clientId)) {
                    Long tenantId = securityUserInfo.getTenantId();
                    SysUserClientService sysUserClientService = SpringUtil.getBean(SysUserClientService.class);
                    sysUserClientService.deleteHisClientUsed(currentUserId, clientId.trim(), tenantId);
                }
            }
            removeAuthCookie(accessToken, originalUserToken, response);
        }
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Type", "application/json;charset=utf-8");
        response.getWriter().write(BaseResult.ofSuccess().toString());
        response.getWriter().flush();
        response.getWriter().close();
    }

    public void removeAuthCookie(String accessToken, String originalUserToken, HttpServletResponse response) {
        try {
            String token = accessToken;
            if (!StrUtil.isBlank(originalUserToken)) {
                token = originalUserToken;
            }
            Cookie cookie = new Cookie("Erp-Auth-Token", token);
            if (authProperty != null && StrUtil.isNotBlank(authProperty.getAuthDomain())) {
                String domain = authProperty.getAuthDomain();
                cookie.setDomain(domain);
                log.info("Cookie移除成功，域名: {}", domain);
            } else {
                log.warn("AuthProperty 未配置或 authDomain 为空，使用默认配置移除 Cookie");
            }
            cookie.setPath("/");
            cookie.setHttpOnly(false);
            cookie.setMaxAge(0);
            response.addCookie(cookie);
        } catch (Exception e) {
            log.error("移除Cookie失败", e);
        }
    }
}
