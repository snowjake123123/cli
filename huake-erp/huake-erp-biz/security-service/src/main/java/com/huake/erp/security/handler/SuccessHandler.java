package com.huake.erp.security.handler;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.common.tools.util.ResponseResult;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.security.contants.LoginConstants;
import com.huake.erp.security.core.JhOAuth2AccessToken;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.property.AuthProperty;
import com.huake.erp.security.property.HuakeRedisProperties;
import com.huake.erp.security.service.TenantRemovalLoginGuard;
import com.huake.erp.security.service.LoginAttemptService;
import com.huake.erp.security.utils.GetHttpUtil;
import com.huake.erp.user.entity.SysUserClient;
import com.huake.erp.user.enums.EquipmentTypeEnum;
import com.huake.erp.user.enums.LoginTypeEnum;
import com.huake.erp.user.service.SysLoginLogService;
import com.huake.erp.user.service.SysUserClientService;
import com.huake.erp.user.util.OnlineUserUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.common.tools.contants.SecCacheKey.ACCESS_USER;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_LOGOUT_APP;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_LOGOUT_PC;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_TO_ACCESS_PC;
import static com.huake.erp.common.tools.contants.SecCacheKey.DUPLICATE_LOGIN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_TOKEN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_USER;


/**
 * 用户登陆成功后，用户信息写入缓存
 *
 * @author Liuzy
 * @since 2023-05-10
 */
@Slf4j
@Component
public class SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Resource
    private TenantRemovalLoginGuard tenantRemovalLoginGuard;

    @Resource
    private SysLoginLogService loginLogService;

    @Resource
    private ThreadPoolTaskExecutor executor;

    @Resource
    private HuakeRedisProperties property;

    @Resource
    private SysUserClientService sysUserClientService;

    @Resource
    private ThreadPoolTaskExecutor clientBindingTaskExecutor;

    @Resource
    private AuthProperty authProperty;

    @Resource
    private LoginAttemptService loginAttemptService;


    /**
     * 认证成功后调用信息
     *
     * @param request        the request which caused the successful authentication
     * @param response       the response
     * @param authentication the <tt>Authentication</tt> object which was created during
     *                       the authentication process.
     * @throws IOException HttpServletResponse 向缓冲区输入流时出现的异常
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        String loginType = (String) request.getAttribute(LoginConstants.LOGIN_TYPE);
        boolean isSwitch = CharSequenceUtil.isNotBlank(loginType) && CharSequenceUtil.equalsIgnoreCase(loginType, LoginConstants.LOGIN_TYPE_VALUE);
        clearAuthenticationAttributes(request);
        // 登录成功清零账号维度失败计数与锁定状态（登录防爆破 P1）；切换组织/切换用户场景无需处理
        if (!isSwitch) {
            String loginUsername = request.getParameter("username");
            if (CharSequenceUtil.isNotBlank(loginUsername)) {
                loginAttemptService.clear(loginUsername);
            }
        }
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Type", "application/json;charset=utf-8");
        SecurityUserInfo securityUserInfo = (SecurityUserInfo) authentication.getPrincipal();
        tenantRemovalLoginGuard.check(securityUserInfo.getTenantId());
        String accessToken = UUID.fastUUID().toString().replace("-", "");
        securityUserInfo.setAccessToken(accessToken);
        if (Objects.isNull(securityUserInfo.getOriginalUser())) {
            SecurityUserInfo originalUserInfo = BeanUtil.copyProperties(securityUserInfo, SecurityUserInfo.class);
            securityUserInfo.setOriginalUser(originalUserInfo);
        }
        String clientType = ClientTypeUtil.getClientType(request);
        if (!isSwitch) {
            if (CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    && Boolean.TRUE.equals(securityUserInfo.getIsDefaultPwd())) {
                throw new BearerTokenException(AuthErrorCode.USER_PASS_INIT.getMessage(), AuthErrorCode.USER_PASS_INIT.getCode());
            }
            String userLogoutKey = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? ACCOUNT_LOGOUT_APP : ACCOUNT_LOGOUT_PC;
            RedisUtil.delete(userLogoutKey + securityUserInfo.getAccountId());
        }
        //同一个账号登录，先删除之前的token
        if (Boolean.TRUE.equals(property.getIsOpenDuplicateLoginWarning()) && !isSwitch) {
            removeAuth(securityUserInfo.getUserId(), clientType);
        }

        // 在主线程中提取 clientId
        // 提取并判断 clientId
        String clientIdHeader = request.getHeader("ClientId");
        final String finalTrimClientId;

        if (CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                && CharSequenceUtil.isNotBlank(clientIdHeader)) {
            finalTrimClientId = clientIdHeader.trim();
        } else {
            finalTrimClientId = null;
        }

        // 异步绑定 clientId
        if (finalTrimClientId != null) {
            Long userId = securityUserInfo.getUserId();
            Long tenantId = securityUserInfo.getTenantId();
            clientBindingTaskExecutor.execute(() -> {
                try {
                    // 查询当前用户信息
                    boolean exists = sysUserClientService.existsByUserIdAndClientId(userId, finalTrimClientId, tenantId);
                    if (exists) {
                        // 新增用户的client信息
                        SysUserClient userClient = new SysUserClient();
                        userClient.setId(IdWorker.getId());
                        userClient.setUserId(userId);
                        userClient.setClientId(finalTrimClientId);
                        userClient.setLastLoginTime(DateUtil.date());
                        userClient.setTenantId(tenantId);
                        sysUserClientService.save(userClient);
                    }
                } catch (Exception e) {
                    log.error("异步绑定 clientId 失败: userId={}, clientId={}", userId, finalTrimClientId, e);
                }
            });
        }

        String originalUserToken = (String) request.getAttribute(LoginConstants.ORIGINAL_USER_TOKEN);
        // 设置并创建 token
        createAndWriteCache(accessToken, response, securityUserInfo, originalUserToken, isSwitch, clientType);
        // 写入Cookie
        setAuthCookie(accessToken, originalUserToken, response);
        // 记录登录日志
        recordLogin(request, securityUserInfo, loginType, isSwitch);
        response.getWriter().flush();
        response.getWriter().close();
    }

    private void recordLogin(HttpServletRequest request, SecurityUserInfo securityUserInfo, String loginType, boolean isSwitch) {
        Boolean b = GetHttpUtil.isMobileDevice(request);
        String finalIp = ServletUtil.getClientIP(request);
        executor.execute(() -> loginLogService.createLoginLog(finalIp, securityUserInfo,
                CharSequenceUtil.isNotBlank(loginType) && Boolean.TRUE.equals(isSwitch)
                        ? LoginTypeEnum.CHECK_LOGIN : LoginTypeEnum.LOGIN, Boolean.TRUE.equals(b)
                        ? EquipmentTypeEnum.MOBILE : EquipmentTypeEnum.PC,
                CharSequenceUtil.equals(loginType, LoginConstants.SWITCH_SOURCE_VALUE)));
    }


    /**
     * 创建token 并 写token 到redis缓存
     *
     * @param response         HttpServletResponse
     * @param securityUserInfo 用户信息
     */
    private void createAndWriteCache(String accessToken, HttpServletResponse response,
                                     SecurityUserInfo securityUserInfo,
                                     String originalUserToken,
                                     boolean isSwitch,
                                     String clientType) throws IOException {
        SecurityUtil.prepareBaseCurrencySession(securityUserInfo);
        Map<String, Object> objectMap = new HashMap<>(4);
        //登录成功后，设置用户信息
        //检查登录则设置检查用户id+当前用户id为key的用户信息
        Long currentAccountId = securityUserInfo.getAccountId();
        Long originalAccountId = securityUserInfo.getOriginalUser().getAccountId();
        Long originalUserId = securityUserInfo.getOriginalUser().getUserId();
        Long currentUserId = securityUserInfo.getUserId();
        JhOAuth2AccessToken accessTokenValue = new JhOAuth2AccessToken(accessToken, currentAccountId, currentUserId);
        if (isSwitch) {
            objectMap.put(ORIGINAL_ACCESS_TOKEN + accessToken, accessTokenValue);
            objectMap.put(ORIGINAL_ACCESS_USER + originalUserId, originalUserToken);
            // 切换账号Token映射，根据客户端类型区分PC/APP端
            String switchAccountAccessKey = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? SecCacheKey.ACCOUNT_TO_ACCESS_APP : ACCOUNT_TO_ACCESS_PC;
            objectMap.put(switchAccountAccessKey + currentUserId + originalAccountId, accessTokenValue);
        } else {
            // 正常登录则设置用户id为key的用户信息
            String userIdToAccess = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? SecCacheKey.ACCOUNT_TO_ACCESS_APP : SecCacheKey.ACCOUNT_TO_ACCESS_PC;
            objectMap.put(userIdToAccess + currentUserId, accessTokenValue);
            //正常登录设置在线用户
            if (!securityUserInfo.getIsTenantAdmin()) {
                OnlineUserUtil.set(securityUserInfo.getTenantId(), securityUserInfo.getAccountId(),
                        securityUserInfo.getUserId(), ClientTypeEnum.valueOf(clientType));
            }
            //设置本次登陆的设备标志
            Map<String, String> map = new HashMap<>();
            map.put(accessToken, clientType);
            RedisUtil.hashSet(DUPLICATE_LOGIN + currentUserId, map, property.getDuplicateLoginWarningTimeToLive());
        }
        objectMap.put(ACCESS_USER + accessToken, securityUserInfo);
        objectMap.put(SecCacheKey.SIMPLE_USER + accessToken, SimpleUserInfo.from(securityUserInfo));
        //批量写入redis and 设置过期时间
        objectMap.forEach((k, v) -> RedisUtil.strSet(k, v, property.getAccessTokenTimeToLive()));
        response.getWriter().write(ResponseResult.ok(accessTokenValue).toString());
    }


    /**
     * 移除被踢掉用户的缓存信息
     *
     * @param currentUserId 当前登录用户id
     * @param clientType    登录客户端类型
     */
    public void removeAuth(Long currentUserId, String clientType) {
        try {
            String userIdToAccess = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? SecCacheKey.ACCOUNT_TO_ACCESS_APP
                    : SecCacheKey.ACCOUNT_TO_ACCESS_PC;
            String userIdToAccessKey = userIdToAccess + currentUserId;

            JhOAuth2AccessToken auth2AccessToken = RedisUtil.strGet(userIdToAccessKey);
            if (ObjectUtil.isNotNull(auth2AccessToken)) {
                String accessToken = auth2AccessToken.getToken();

                // 检查登录不判定重复登陆
                if (Boolean.TRUE.equals(RedisUtil.strExistKey(ORIGINAL_ACCESS_TOKEN + accessToken))) {
                    return;
                }

                // 判断当前登录用户上次登陆是否为相同设备类型
                String duplicateLoginKey = DUPLICATE_LOGIN + currentUserId;
                String existingClientType = RedisUtil.hashGet(duplicateLoginKey, accessToken);

                if (CharSequenceUtil.isNotBlank(existingClientType) && CharSequenceUtil.equals(existingClientType, clientType)) {
                    // 只删除当前用户的token相关信息，不影响原始用户
                    RedisUtil.strDelByKeys(userIdToAccessKey);
                    RedisUtil.hashDelByKeyAndHashKey(duplicateLoginKey, accessToken);
                    log.info("kicked out token for userId:{} on client:{}", currentUserId, clientType);
                }
            }
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }

    /**
     * 移除用户已认证的缓存信息 反射 误删
     *
     * @param userId {@link SecurityUserInfo}
     */
    @ReflectionMethod
    public void removeLoginUserAuth(Long userId) {
        String pcUserIdToAccessKey = SecCacheKey.ACCOUNT_TO_ACCESS_PC + userId;
        String appUserIdToAccessKey = SecCacheKey.ACCOUNT_TO_ACCESS_APP + userId;
        JhOAuth2AccessToken pcAccessToken = RedisUtil.strGet(pcUserIdToAccessKey);
        JhOAuth2AccessToken appAccessToken = RedisUtil.strGet(appUserIdToAccessKey);
        List<String> keys = new ArrayList<>();
        if (ObjectUtil.isNotNull(pcAccessToken)) {
            if (Boolean.TRUE.equals(RedisUtil.strExistKey(ORIGINAL_ACCESS_TOKEN + pcAccessToken.getToken()))) {
                return;
            }
            keys.add(ACCESS_USER + pcAccessToken.getToken());
            keys.add(SecCacheKey.SIMPLE_USER + pcAccessToken.getToken());
            keys.add(ORIGINAL_ACCESS_USER + userId);
        }
        if (ObjectUtil.isNotNull(appAccessToken)) {
            keys.add(ACCESS_USER + appAccessToken.getToken());
            keys.add(SecCacheKey.SIMPLE_USER + appAccessToken.getToken());
        }
        RedisUtil.strDelByKeys(keys);
    }

    public void setAuthCookie(String accessToken, String originalUserToken, HttpServletResponse response) {
        try {
            String token = accessToken;
            if (!StrUtil.isBlank(originalUserToken)) {
                token = originalUserToken;
            }
            Cookie cookie = new Cookie("Erp-Auth-Token", token);
            String domain = authProperty.getAuthDomain();
            cookie.setDomain(domain);
            cookie.setPath("/");
            cookie.setHttpOnly(false);
            cookie.setMaxAge(7 * 24 * 60 * 60);
            response.addCookie(cookie);
            log.info("Cookie设置成功，域名: {}", domain);
        } catch (Exception e) {
            log.error("设置Cookie失败", e);
        }
    }
}
