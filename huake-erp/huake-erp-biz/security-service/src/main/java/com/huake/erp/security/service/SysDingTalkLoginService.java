package com.huake.erp.security.service;

import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.config.SysDingTalkSdkProperties;
import com.huake.erp.user.entity.SysDingTalkOrg;
import com.huake.erp.user.entity.SysDingTalkUserBinding;
import com.huake.erp.user.enums.SysDingTalkOrgStatusEnum;
import com.huake.erp.user.service.SysDingTalkOrgService;
import com.huake.erp.user.service.SysDingTalkSdkClient;
import com.huake.erp.user.service.SysDingTalkUserBindingService;
import com.huake.erp.user.vo.resp.SysDingTalkUserInfoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 钉钉扫码登录服务
 * <p>
 * OAuth state生成与消费、授权码换Token、用户身份解析、一次性resultCode、标准会话签发。
 *
 * @author lwk
 * @since 2026-07-22
 */
@Slf4j
@Service
public class SysDingTalkLoginService {

    private static final String KEY_LOGIN_STATE = "DINGTALK:LOGIN_STATE:";
    private static final String KEY_LOGIN_RESULT = "DINGTALK:LOGIN_RESULT:";

    @Resource
    private SysDingTalkOrgService orgService;
    @Resource
    private SysDingTalkUserBindingService userBindingService;
    @Resource
    private SysDingTalkSdkClient sdkClient;
    @Resource
    private SysDingTalkSdkProperties sdkProperties;
    @Resource
    private SecurityUserInfoService userInfoService;
    @Resource
    private AuthenticationSessionService sessionService;

    /**
     * 获取OAuth授权地址
     */
    public String authorize(Long orgId, String clientType) {
        SysDingTalkOrg org = orgService.getByTenantAndOrg(null, orgId);
        if (org == null || org.getBindStatus() == null
                || org.getBindStatus() != SysDingTalkOrgStatusEnum.ACTIVE.getValue()) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_ACTIVE);
        }
        String state = UUID.fastUUID().toString().replace("-", "");
        Map<String, Object> stateData = new HashMap<>(4);
        stateData.put("orgId", orgId);
        stateData.put("clientType", clientType);
        stateData.put("clientId", org.getClientId());
        RedisUtil.strSet(KEY_LOGIN_STATE + state, stateData, sdkProperties.getOauthStateTtl());

        String redirectUri = URLEncoder.encode(sdkProperties.getLoginRedirectUri(), StandardCharsets.UTF_8);
        return sdkProperties.getOauthAuthorizeUrl()
                + "?redirect_uri=" + redirectUri
                + "&response_type=code&client_id=" + org.getClientId()
                + "&scope=openid&state=" + state + "&prompt=consent";
    }

    /**
     * OAuth回调处理
     */
    public String callback(String authCode, String state) {
        Map<String, Object> stateData = RedisUtil.strGet(KEY_LOGIN_STATE + state);
        if (stateData == null) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_OAUTH_STATE_INVALID);
        }
        RedisUtil.delete(KEY_LOGIN_STATE + state);

        String clientId = (String) stateData.get("clientId");
        String clientType = (String) stateData.get("clientType");
        Long orgId = (Long) stateData.get("orgId");

        SysDingTalkOrg org = orgService.getByTenantAndOrg(null, orgId);
        if (org == null) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_BINDING_NOT_ACTIVE);
        }

        String userAccessToken = sdkClient.getUserAccessToken(clientId, org.getClientSecret(), authCode);

        SysDingTalkUserInfoDto userInfo = sdkClient.getUserInfo(userAccessToken, authCode);
        // 按dingOrgId + unionId查询有效绑定
        LambdaQueryWrapper<SysDingTalkUserBinding> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDingTalkUserBinding::getDingOrgId, org.getId())
                .eq(SysDingTalkUserBinding::getUnionId, userInfo.getUnionId());
        SysDingTalkUserBinding binding = userBindingService.getOne(queryWrapper);


        String resultCode = UUID.fastUUID().toString().replace("-", "");
        Map<String, Object> resultData = new HashMap<>(8);
        resultData.put("clientType", clientType);
        resultData.put("orgId", orgId);
        resultData.put("bound", binding != null && binding.getUserId() != null);
        if (binding != null && binding.getUserId() != null) {
            resultData.put("userId", binding.getUserId());
        }
        RedisUtil.strSet(KEY_LOGIN_RESULT + resultCode, resultData, sdkProperties.getLoginResultTtl());
        return resultCode;
    }

    /**
     * 消费登录结果票据，签发标准会话
     */
    public String consumeResult(String resultCode, String clientType) {
        Map<String, Object> resultData = RedisUtil.strGet(KEY_LOGIN_RESULT + resultCode);
        if (resultData == null) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_LOGIN_TICKET_INVALID);
        }
        RedisUtil.delete(KEY_LOGIN_RESULT + resultCode);

        Boolean bound = (Boolean) resultData.get("bound");
        if (!Boolean.TRUE.equals(bound)) {
            throw new ServiceException(SysDingTalkErrorCode.DINGTALK_USER_NOT_BOUND);
        }

        Long userId = (Long) resultData.get("userId");
        String savedClientType = (String) resultData.get("clientType");
        String effectiveClientType = clientType != null ? clientType : savedClientType;

        SecurityUserInfo userInfo = userInfoService.findUserByUserId(userId, effectiveClientType);
        return sessionService.signSession(userInfo, effectiveClientType, false);
    }
}
