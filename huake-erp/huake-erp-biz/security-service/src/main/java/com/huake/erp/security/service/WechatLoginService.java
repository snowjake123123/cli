package com.huake.erp.security.service;


import com.huake.erp.model.base.response.BaseResult;

import javax.servlet.http.HttpServletRequest;

/**
 * 微信登录服务接口
 *
 * @author snow
 */
public interface WechatLoginService {

    /**
     * 获取微信授权URL
     */
    String getWechatAuthUrl(String redirectUri, Long tenantId);

    /**
     * 微信登录回调处理
     */
    BaseResult<?> handleWechatCallback(String code, String state, HttpServletRequest request);

    /**
     * 绑定微信账号
     */
    BaseResult<?> bindWechatAccount(Long userId, Long accountId, String code, Long tenantId);

    BaseResult<Object> unbindThirdLogin(Long userId, Long accountId, Integer loginType);

    BaseResult<?> wechatCallbackLogin(Long userId, HttpServletRequest request);
}
