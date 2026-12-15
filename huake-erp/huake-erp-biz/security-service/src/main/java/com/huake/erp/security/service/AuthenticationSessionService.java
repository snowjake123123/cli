package com.huake.erp.security.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.security.core.JhOAuth2AccessToken;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.property.HuakeRedisProperties;
import com.huake.erp.user.util.OnlineUserUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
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
 * 标准认证会话签发服务
 * <p>
 * 从 {@link com.huake.erp.security.handler.SuccessHandler} 和
 * {@link WechatLoginServiceImpl} 抽取的共享会话签发逻辑。
 * 密码登录、微信登录和钉钉登录均调用此服务，避免多套认证事实。
 *
 * @author lwk
 * @since 2026-07-22
 */
@Slf4j
@Service
public class AuthenticationSessionService {

    @Resource
    private HuakeRedisProperties property;

    /**
     * 签发与租户清理禁用操作使用同一租户行锁，防止撤销后补签新会话。
     */
    @Resource
    private TenantRemovalLoginGuard tenantRemovalLoginGuard;

    /**
     * 签发标准会话
     * <p>
     * 生成UUID token、设置originalUser、写入Redis（ACCESS_USER/SIMPLE_USER/ACCOUNT_TO_ACCESS）、
     * 设置在线用户、踢出旧登录。复用自 SuccessHandler 和 WechatLoginServiceImpl 的 createAndWriteCache。
     *
     * @param userInfo   用户信息（需已填充角色、菜单、部门等）
     * @param clientType 客户端类型（pc/mobile）
     * @param isSwitch   是否切换账号登录
     * @return 生成的 accessToken
     */
    @Transactional(rollbackFor = Exception.class)
    public String signSession(SecurityUserInfo userInfo, String clientType, boolean isSwitch) {
        SecurityUtil.prepareBaseCurrencySession(userInfo);
        tenantRemovalLoginGuard.check(userInfo.getTenantId());
        String accessToken = UUID.fastUUID().toString().replace("-", "");
        userInfo.setAccessToken(accessToken);

        if (Objects.isNull(userInfo.getOriginalUser())) {
            SecurityUserInfo originalUserInfo = BeanUtil.copyProperties(userInfo, SecurityUserInfo.class);
            userInfo.setOriginalUser(originalUserInfo);
        }

        // 移动端初始密码校验
        if (CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                && !isSwitch
                && Boolean.TRUE.equals(userInfo.getIsDefaultPwd())) {
            throw new BearerTokenException(AuthErrorCode.USER_PASS_INIT.getMessage(), AuthErrorCode.USER_PASS_INIT.getCode());
        }

        // 清除登出标记
        if (!isSwitch) {
            String userLogoutKey = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? ACCOUNT_LOGOUT_APP : ACCOUNT_LOGOUT_PC;
            RedisUtil.delete(userLogoutKey + userInfo.getAccountId());
        }

        // 踢出旧登录
        if (Boolean.TRUE.equals(property.getIsOpenDuplicateLoginWarning()) && !isSwitch) {
            removeAuth(userInfo.getUserId(), clientType);
        }

        // 写入Redis
        Map<String, Object> objectMap = new HashMap<>(4);
        Long currentAccountId = userInfo.getAccountId();
        Long originalAccountId = userInfo.getOriginalUser().getAccountId();
        Long originalUserId = userInfo.getOriginalUser().getUserId();
        Long currentUserId = userInfo.getUserId();
        JhOAuth2AccessToken accessTokenValue = new JhOAuth2AccessToken(accessToken, currentAccountId, currentUserId);

        if (isSwitch) {
            objectMap.put(ORIGINAL_ACCESS_TOKEN + accessToken, accessTokenValue);
            objectMap.put(ORIGINAL_ACCESS_USER + originalUserId, accessToken);
            String switchKey = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? SecCacheKey.ACCOUNT_TO_ACCESS_APP : ACCOUNT_TO_ACCESS_PC;
            objectMap.put(switchKey + currentUserId + originalAccountId, accessTokenValue);
        } else {
            String userIdToAccess = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? SecCacheKey.ACCOUNT_TO_ACCESS_APP : SecCacheKey.ACCOUNT_TO_ACCESS_PC;
            objectMap.put(userIdToAccess + currentUserId, accessTokenValue);
            if (!userInfo.getIsTenantAdmin()) {
                OnlineUserUtil.set(userInfo.getTenantId(), userInfo.getAccountId(),
                        userInfo.getUserId(), ClientTypeEnum.valueOf(clientType));
            }
            Map<String, String> dupMap = new HashMap<>();
            dupMap.put(accessToken, clientType);
            RedisUtil.hashSet(DUPLICATE_LOGIN + currentUserId, dupMap, property.getDuplicateLoginWarningTimeToLive());
        }
        objectMap.put(ACCESS_USER + accessToken, userInfo);
        objectMap.put(SecCacheKey.SIMPLE_USER + accessToken, SimpleUserInfo.from(userInfo));
        objectMap.forEach((k, v) -> RedisUtil.strSet(k, v, property.getAccessTokenTimeToLive()));

        log.info("Session signed, userId={}, clientType={}, isSwitch={}", currentUserId, clientType, isSwitch);
        return accessToken;
    }

    /**
     * 移除被踢掉用户的缓存信息（复用自 SuccessHandler.removeAuth）
     */
    private void removeAuth(Long currentUserId, String clientType) {
        try {
            String userIdToAccess = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? SecCacheKey.ACCOUNT_TO_ACCESS_APP : SecCacheKey.ACCOUNT_TO_ACCESS_PC;
            String userIdToAccessKey = userIdToAccess + currentUserId;
            JhOAuth2AccessToken oldToken = RedisUtil.strGet(userIdToAccessKey);
            if (oldToken != null) {
                String accessToken = oldToken.getToken();
                if (Boolean.TRUE.equals(RedisUtil.strExistKey(ORIGINAL_ACCESS_TOKEN + accessToken))) {
                    return;
                }
                String duplicateLoginKey = DUPLICATE_LOGIN + currentUserId;
                String existingClientType = RedisUtil.hashGet(duplicateLoginKey, accessToken);
                if (CharSequenceUtil.isNotBlank(existingClientType)
                        && CharSequenceUtil.equals(existingClientType, clientType)) {
                    RedisUtil.strDelByKeys(userIdToAccessKey);
                    RedisUtil.hashDelByKeyAndHashKey(duplicateLoginKey, accessToken);
                }
            }
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }
    }
}
