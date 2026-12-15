package com.huake.erp.security.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.exception.BearerTokenException;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.AuthErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.contants.LoginConstants;
import com.huake.erp.security.core.JhOAuth2AccessToken;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.security.property.HuakeRedisProperties;
import com.huake.erp.security.utils.GetHttpUtil;
import com.huake.erp.user.dao.SysUserThirdLoginMapper;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysUserThirdLogin;
import com.huake.erp.user.enums.EquipmentTypeEnum;
import com.huake.erp.user.enums.LoginTypeEnum;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysLoginLogService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserThirdLoginService;
import com.huake.erp.user.util.OnlineUserUtil;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static com.huake.erp.common.tools.contants.SecCacheKey.ACCESS_USER;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_LOGOUT_APP;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_LOGOUT_PC;
import static com.huake.erp.common.tools.contants.SecCacheKey.ACCOUNT_TO_ACCESS_PC;
import static com.huake.erp.common.tools.contants.SecCacheKey.DUPLICATE_LOGIN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_TOKEN;
import static com.huake.erp.common.tools.contants.SecCacheKey.ORIGINAL_ACCESS_USER;

/**
 * 微信登录服务实现类
 *
 * @author snow
 */
@Service
@Slf4j
public class WechatLoginServiceImpl implements WechatLoginService {

    @Value("${wechat.appid}")
    private String appid;

    @Value("${wechat.secret}")
    private String secret;

    @Value("${wechat.app.appid}")
    private String appidApp;

    @Value("${wechat.app.secret}")
    private String secretApp;

    @Value("${wechat.grant-type:authorization_code}")
    private String grantType;

    @Resource
    private HuakeRedisProperties property;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private SysUserThirdLoginService sysUserThirdLoginService;

    @Autowired
    private SysAccountService sysAccountService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private SecurityUserInfoService userInfoService;

    @Resource
    private SysLoginLogService loginLogService;

    @Resource
    private ThreadPoolTaskExecutor executor;

    @Resource
    private OutboxService outboxService;

    /**
     * 微信授权URL
     */
    private static final String WECHAT_AUTH_URL = "https://open.weixin.qq.com/connect/oauth2/authorize";

    /**
     * 微信获取access_token URL
     */
    private static final String WECHAT_ACCESS_TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token";

    /**
     * 微信获取用户信息URL
     */
    private static final String WECHAT_USER_INFO_URL = "https://api.weixin.qq.com/sns/userinfo";
    @Autowired
    private SysUserThirdLoginMapper sysUserThirdLoginMapper;

    @Override
    public String getWechatAuthUrl(String redirectUri, Long tenantId) {
        if (tenantId == null) {
            throw new IllegalArgumentException("租户ID不能为空");
        }
        // 生成随机state参数，用于防止CSRF攻击，格式: 随机字符串_租户ID
        String state = UUID.randomUUID().toString().replaceAll("-", "") + "_" + tenantId;

        // 构建微信授权URL
        return UriComponentsBuilder.fromHttpUrl(WECHAT_AUTH_URL)
                .queryParam("appid", appid)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", "snsapi_userinfo") // 需用户授权获取头像昵称等信息
                .queryParam("state", state)
                .queryParam("connect_redirect", "1#wechat_redirect")
                .toUriString();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<?> handleWechatCallback(String code, String state, HttpServletRequest request) {
        try {
            // 验证参数有效性
            if (code == null || code.isEmpty() || state == null || state.isEmpty()) {
                return BaseResult.ofFail(AdminErrorCode.CODE_AND_STATE_PARAMETERS_CANNOT_EMPTY);
            }
            int type;
            try {
                type = Integer.parseInt(state);
            } catch (NumberFormatException e) {
                return BaseResult.ofFail(AdminErrorCode.FORMAT_OF_THE_STATE_PARAMETER_IS_INCORRECT);
            }
            // 1. 获取access_token和openid
            JSONObject accessTokenResult = getAccessToken(code, type);
            if (accessTokenResult == null) {
                return BaseResult.ofFail(AdminErrorCode.OBTAINING_ACCESS_TOKEN_RETURNS_AN_EMPTY_RESULT);
            }
            if (accessTokenResult.containsKey("errcode")) {
                return BaseResult.ofFailWithArgs(AdminErrorCode.FAILED_TO_OBTAIN_THE_ACCESS_TOKEN,
                        accessTokenResult.getString("errmsg"),
                        accessTokenResult.getString("errcode"));
            }
            String accessToken = accessTokenResult.getString("access_token");
            String openid = accessTokenResult.getString("openid");
            String unionid = accessTokenResult.getString("unionid");
            // 验证核心参数
            if (openid == null || openid.isEmpty()) {
                return BaseResult.ofFail(AdminErrorCode.OPENID_CANNOT_OBTAINED);
            }
            // 2. 获取用户信息
            JSONObject userInfo = getUserInfo(accessToken, openid);
            if (userInfo == null) {
                return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
            }
            if (userInfo.containsKey("errcode")) {
                return BaseResult.ofFailWithArgs(UserErrorCode.FAILED_TO_OBTAIN_USER_INFORMATION,
                        userInfo.getString("errmsg"),
                        userInfo.getString("errcode"));
            }
            // 3. 查找是否已绑定用户
            SysUserThirdLogin thirdLogin = sysUserThirdLoginService.getByTypeAndIdentifier(1, unionid);
            if (thirdLogin != null) {
                // 已绑定，直接登录
                SysAccount sysAccount = sysAccountService.getById(thirdLogin.getAccountId());
                if (sysAccount == null) {
                    return BaseResult.ofFail(UserErrorCode.BOUND_USER_ACCOUNT_DOES_NOT_EXIST);
                }
                // 检查用户状态
                if (sysAccount.getAccountStatus() != null && sysAccount.getAccountStatus() != 0) {
                    return BaseResult.ofFail(UserErrorCode.USER_ACCOUNT_HAS_BEEN_DISABLED);
                }
                // 查询账号对应的租户 如果是多租户 需要用户指定本次登录的租户 如果是单一租户 直接登录
                List<SysTenantOrgVo> tenantOrgVos = sysUserQueryService.getTenantOrgByAccountId(sysAccount.getAccountId());
                long count = tenantOrgVos.stream().map(SysTenantOrgVo::getOrgId).distinct().count();
                if (count > 1) {
                    JSONObject result = new JSONObject();
                    result.put("org", tenantOrgVos);
                    result.put("isBound", true);
                    result.put("wechatInfo", userInfo);
                    result.put("openid", openid);
                    result.put("unionid", unionid);
                    return BaseResult.ofSuccess(result);
                }
                if (count <= 0) {
                    return BaseResult.ofFail(UserErrorCode.USER_HAS_NO_TENANT_TO_LOGIN);
                }
                Long userId = tenantOrgVos.get(0).getUserId();
                // 生成令牌
                String token = generateToken(userId.toString());
                String originalUserToken = generateToken(userId.toString());
                if (token == null) {
                    return BaseResult.ofFail(UserErrorCode.TOKEN_GENERATION_FAILED);
                }
                String loginType = (String) request.getAttribute(LoginConstants.LOGIN_TYPE);
                boolean isSwitch = CharSequenceUtil.isNotBlank(loginType) && CharSequenceUtil.equalsIgnoreCase(loginType, LoginConstants.LOGIN_TYPE_VALUE);
                String clientType = ClientTypeUtil.getClientType(request);
                SecurityUserInfo newUser = userInfoService.findUserByUserId(userId, clientType);
                newUser.setAccessToken(token);
                if (Objects.nonNull(newUser.getOriginalUser())
                        && !Objects.equals(newUser.getOriginalUser().getUserId(), newUser.getUserId())) {
                    newUser.setOriginalUser(newUser.getOriginalUser());
                    originalUserToken = generateToken(newUser.getOriginalUser().getUserId().toString());
                } else {
                    SecurityUserInfo originalUserInfo = BeanUtil.copyProperties(newUser, SecurityUserInfo.class);
                    newUser.setOriginalUser(originalUserInfo);
                }
                createAndWriteCache(token, newUser, originalUserToken, isSwitch, clientType);
                // 记录登录日志
                recordLogin(request, newUser, loginType, isSwitch);

                // 返回用户信息
                JSONObject result = new JSONObject();
                result.put("token", token);
                result.put("user", newUser);
                result.put("isBound", true);
                result.put("wechatInfo", userInfo);
                result.put("openid", openid);
                result.put("unionid", unionid);
                return BaseResult.ofSuccess(result);
            } else {
                // 未绑定，返回微信用户信息，前端引导用户绑定
                JSONObject result = new JSONObject();
                result.put("wechatInfo", userInfo);
                result.put("openid", openid);
                result.put("unionid", unionid);
                result.put("isBound", false);
                return BaseResult.ofSuccess(result);
            }
        } catch (RestClientException e) {
            log.error("微信接口调用失败", e);
            return BaseResult.ofFail(AdminErrorCode.WECHAT_INTERFACE_CALL_FAILED);
        } catch (Exception e) {
            log.error("微信登录处理失败", e);
            return BaseResult.ofFail(AdminErrorCode.WECHAT_LOGIN_PROCESSING_FAILED);
        }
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<?> wechatCallbackLogin(Long userId, HttpServletRequest request) {
        // 生成令牌
        String token = generateToken(userId.toString());
        String originalUserToken = generateToken(userId.toString());
        if (token == null) {
            return BaseResult.ofFail(UserErrorCode.TOKEN_GENERATION_FAILED);
        }
        String loginType = (String) request.getAttribute(LoginConstants.LOGIN_TYPE);
        boolean isSwitch = CharSequenceUtil.isNotBlank(loginType) && CharSequenceUtil.equalsIgnoreCase(loginType, LoginConstants.LOGIN_TYPE_VALUE);
        String clientType = ClientTypeUtil.getClientType(request);
        SecurityUserInfo newUser = userInfoService.findUserByUserId(userId, clientType);
        newUser.setAccessToken(token);
        if (Objects.nonNull(newUser.getOriginalUser())
                && !Objects.equals(newUser.getOriginalUser().getUserId(), newUser.getUserId())) {
            newUser.setOriginalUser(newUser.getOriginalUser());
            originalUserToken = generateToken(newUser.getOriginalUser().getUserId().toString());
        } else {
            SecurityUserInfo originalUserInfo = BeanUtil.copyProperties(newUser, SecurityUserInfo.class);
            newUser.setOriginalUser(originalUserInfo);
        }
        try {
            createAndWriteCache(token, newUser, originalUserToken, isSwitch, clientType);
            // 记录登录日志
            recordLogin(request, newUser, loginType, isSwitch);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // 返回用户信息
        JSONObject result = new JSONObject();
        result.put("token", token);
        result.put("user", newUser);
        return BaseResult.ofSuccess(result);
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

    private void createAndWriteCache(String accessToken,
                                     SecurityUserInfo securityUserInfo,
                                     String originalUserToken,
                                     boolean isSwitch,
                                     String clientType) throws IOException {

        securityUserInfo.setAccessToken(accessToken);
        SecurityUtil.prepareBaseCurrencySession(securityUserInfo);

        userInfoService.checkTenantLogin(securityUserInfo.getTenantId());

        if (CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                && Boolean.TRUE.equals(securityUserInfo.getIsDefaultPwd())) {
            throw new BearerTokenException(AuthErrorCode.USER_PASS_INIT.getMessage(), AuthErrorCode.USER_PASS_INIT.getCode());
        }
        if (!isSwitch) {
            String userLogoutKey = CharSequenceUtil.equals(clientType, ClientTypeEnum.mobile.name())
                    ? ACCOUNT_LOGOUT_APP : ACCOUNT_LOGOUT_PC;
            RedisUtil.delete(userLogoutKey + securityUserInfo.getAccountId());
        }
        //同一个账号登录，先删除之前的token
        if (Boolean.TRUE.equals(property.getIsOpenDuplicateLoginWarning()) && !isSwitch) {
            removeAuth(securityUserInfo.getUserId(), clientType);
        }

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
            objectMap.put(ACCOUNT_TO_ACCESS_PC + currentUserId + originalAccountId, accessTokenValue);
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
    }

    @Override
    public BaseResult<?> bindWechatAccount(Long userId, Long accountId, String code, Long tenantId) {
        try {
            // 验证参数
            if (accountId == null || code == null || code.isEmpty() || tenantId == null) {
                return BaseResult.ofFail(UserErrorCode.ACCOUNT_ID_CODE_AND_TENANT_ID_CANNOT_EMPTY);
            }
            SysAccount sysAccount = sysAccountService.getById(accountId);
            if (sysAccount == null) {
                return BaseResult.ofFail(UserErrorCode.ACCOUNT_NOT_EXIST);
            }

            // 检查用户状态
            if (sysAccount.getAccountStatus() != null && sysAccount.getAccountStatus() != 0) {
                return BaseResult.ofFail(UserErrorCode.USER_ACCOUNT_HAS_BEEN_DISABLED);
            }

            // 获取access_token和openid
            JSONObject accessTokenResult = getAccessToken(code, 1);
            if (accessTokenResult == null) {
                return BaseResult.ofFail(AdminErrorCode.OBTAINING_ACCESS_TOKEN_RETURNS_AN_EMPTY_RESULT);
            }
            if (accessTokenResult.containsKey("errcode")) {
                return BaseResult.ofFailWithArgs(AdminErrorCode.FAILED_TO_OBTAIN_THE_ACCESS_TOKEN,
                        accessTokenResult.getString("errmsg"),
                        accessTokenResult.getString("errcode"));
            }

            String accessToken = accessTokenResult.getString("access_token");
            String openid = accessTokenResult.getString("openid");
            String unionid = accessTokenResult.getString("unionid");

            if (unionid == null || unionid.isEmpty()) {
                return BaseResult.ofFail(UserErrorCode.UNIONID_CANNOT_OBTAINED);
            }

            // 检查该微信账号是否已绑定其他用户
            SysUserThirdLogin existThirdLogin = sysUserThirdLoginService.getByTypeAndIdentifier(1, unionid);
            if (existThirdLogin != null && !Objects.equals(existThirdLogin.getAccountId(), accountId)) {
                return BaseResult.ofFail(UserErrorCode.WECHAT_ACCOUNT_HAS_BEEN_BOUND_TO_ANOTHER_USER);
            }

            // 2. 获取用户信息
            JSONObject userInfo = getUserInfo(accessToken, openid);
            if (userInfo == null) {
                return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
            }
            if (userInfo.containsKey("errcode")) {
                return BaseResult.ofFailWithArgs(UserErrorCode.FAILED_TO_OBTAIN_USER_INFORMATION,
                        userInfo.getString("errmsg"),
                        userInfo.getString("errcode"));
            }
            // 查询用户是否已有第三方登录记录
            SysUserThirdLogin thirdLogin = sysUserThirdLoginService.getByAccountId(accountId, tenantId);
            Date now = new Date();

            if (thirdLogin == null) {
                // 新增记录
                thirdLogin = new SysUserThirdLogin();
                thirdLogin.setExtraInfo(userInfo.toJSONString());
                thirdLogin.setAccountId(accountId);
                thirdLogin.setTenantId(tenantId);
                thirdLogin.setIdentifier(unionid);
                thirdLogin.setLoginType(1);
                thirdLogin.setCreateTime(now);
                thirdLogin.setUpdateTime(now);
                sysUserThirdLoginService.saveThirdLogin(thirdLogin);
            } else {
                // 更新记录
                thirdLogin.setIdentifier(unionid);
                thirdLogin.setLoginType(1);
                thirdLogin.setUpdateTime(now);
                thirdLogin.setExtraInfo(userInfo.toJSONString());
                sysUserThirdLoginService.updateThirdLogin(thirdLogin);
            }
            return BaseResult.ofSuccess(thirdLogin);
        } catch (RestClientException e) {
            return BaseResult.ofFail(AdminErrorCode.WECHAT_INTERFACE_CALL_FAILED);
        } catch (Exception e) {
            return BaseResult.ofFail(AdminErrorCode.BINDING_OF_THE_WECHAT_ACCOUNT_FAILED);
        }
    }

    /**
     * 获取access_token
     */
    private JSONObject getAccessToken(String code, int type) {
        String url = UriComponentsBuilder.fromHttpUrl(WECHAT_ACCESS_TOKEN_URL)
                .queryParam("appid", appid)
                .queryParam("secret", secret)
                .queryParam("code", code)
                .queryParam("grant_type", grantType)
                .toUriString();
        //app
        if (type == 2) {
            url = UriComponentsBuilder.fromHttpUrl(WECHAT_ACCESS_TOKEN_URL)
                    .queryParam("appid", appidApp)
                    .queryParam("secret", secretApp)
                    .queryParam("code", code)
                    .queryParam("grant_type", grantType)
                    .toUriString();
        }
        log.info("获取access_token: " + url);
        HttpHeaders headers = new HttpHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        log.info("获取access_token response.getBody(): " + response.getBody());
        return JSONObject.parseObject(Objects.requireNonNull(response.getBody()));
    }

    /**
     * 获取用户信息
     */
    private JSONObject getUserInfo(String accessToken, String openid) {
        String url = UriComponentsBuilder.fromHttpUrl(WECHAT_USER_INFO_URL)
                .queryParam("access_token", accessToken)
                .queryParam("openid", openid)
                .queryParam("lang", "zh_CN")
                .toUriString();

        HttpHeaders headers = new HttpHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);
        for (HttpMessageConverter<?> converter : restTemplate.getMessageConverters()) {
            if (converter instanceof StringHttpMessageConverter) {
                // 根据实际情况设置正确的编码
                ((StringHttpMessageConverter) converter).setDefaultCharset(Charset.forName("UTF-8"));
            }
        }
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return JSONObject.parseObject(Objects.requireNonNull(response.getBody()));
    }

    /**
     * 生成令牌，兼容JwtUtils不存在的情况
     */
    private String generateToken(String userId) {
        try {
            return UUID.randomUUID().toString().replaceAll("-", "");
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public BaseResult<Object> unbindThirdLogin(Long userId, Long accountId, Integer loginType) {
        // 1. 校验用户存在
        SysAccount account = sysAccountService.getById(accountId);
        if (account == null) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        // 删除第三方登录记录
        sysUserThirdLoginMapper.deleteDataById(accountId);
        return BaseResult.ofSuccess(AdminErrorCode.UNBINDING_SUCCESSFUL);
    }

}

