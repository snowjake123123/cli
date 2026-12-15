package com.huake.erp.security.controller;

import com.huake.erp.common.tools.util.ResponseResult;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.security.model.LoginCaptchaVo;
import com.huake.erp.security.service.LoginCaptchaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录人机验证码接口（安全报告 P0-4 后续加固，方案二）。
 *
 * <p>前端在收到 {@code 10025}（需要人机验证）或主动预防时调用本接口拉取图片，
 * 登录时随表单提交 {@code captchaId + captchaCode}。</p>
 *
 * <p>免鉴权说明：登录前无用户上下文，通过 {@link IgnoreAuth} 加入忽略认证路径；
 * 接口只读、无参数副作用，且生成行为受网关登录限流（P0-4 IP 令牌桶）保护。</p>
 *
 * @author workbuddy
 * @since 2026-11-04
 */
@Slf4j
@IgnoreAuth
@RestController
@RequestMapping("/login")
public class LoginCaptchaController {

    private final LoginCaptchaService captchaService;

    public LoginCaptchaController(LoginCaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    /**
     * 获取登录图片验证码。
     *
     * @return captchaId + base64 图片
     */
    @GetMapping("/captcha")
    public ResponseResult<LoginCaptchaVo> captcha() {
        return ResponseResult.ok(captchaService.generate());
    }
}
