package com.huake.erp.security.controller;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.service.WechatLoginService;
import com.huake.erp.user.entity.SysUserThirdLogin;
import com.huake.erp.user.service.SysUserThirdLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 微信登录控制器
 *
 * @author snow
 */
@RestController
@RequestMapping("/wechat")
public class WechatLoginController {

    @Autowired
    private WechatLoginService wechatLoginService;
    @Autowired
    private SysUserThirdLoginService thirdLoginService;

    @Value("${wechat.redirect-uri}")
    private String redirectUri;

    /**
     * 获取微信登录授权URL
     */
    @GetMapping("/authUrl")
    public BaseResult<String> getWechatAuthUrl(
            @RequestParam(required = false) String customRedirect,
            @RequestParam Long tenantId) {
        String redirect = customRedirect != null ? customRedirect : redirectUri;
        String authUrl = wechatLoginService.getWechatAuthUrl(redirect, tenantId);
        return BaseResult.ofSuccess(authUrl);
    }

    /**
     * 微信登录回调处理
     */
    @GetMapping("/callback")
    public BaseResult<?> wechatCallback(
            @RequestParam String code,
            @RequestParam String state,
            HttpServletRequest request) {
        return wechatLoginService.handleWechatCallback(code, state, request);
    }

    /**
     * 微信登录回调处理
     */
    @GetMapping("/login")
    public BaseResult<?> wechatCallbackLogin(
            @RequestParam Long userId,
            HttpServletRequest request) {
        return wechatLoginService.wechatCallbackLogin(userId, request);
    }


    @GetMapping("/getBind")
    public BaseResult<SysUserThirdLogin> getBind(
            @RequestParam(required = false) Long userId,
            @RequestParam Long accountId,
            @RequestParam(required = false) Long tenantId) {
        return BaseResult.ofSuccess(thirdLoginService.getByAccountId(accountId, tenantId));
    }

    /**
     * 绑定微信账号
     */
    @PostMapping("/bind")
    public BaseResult<?> bindWechatAccount(
            @RequestParam Long userId,
            @RequestParam Long accountId,
            @RequestParam String code,
            @RequestParam Long tenantId) {
        return wechatLoginService.bindWechatAccount(userId, accountId, code, tenantId);
    }

    /**
     * 解绑第三方登录账号接口
     *
     * @param userId    用户ID
     * @param loginType 第三方登录类型（1:微信,2:QQ,3:微博等）
     * @return 解绑结果
     */
    @PostMapping("/unbind")
    public BaseResult<Object> unbindThirdLogin(
            @RequestParam Long userId,
            @RequestParam Long accountId,
            @RequestParam Integer loginType) {
        return wechatLoginService.unbindThirdLogin(userId, accountId, loginType);
    }
}
