package com.huake.erp.user.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 钉钉对接配置属性
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "dingtalk")
public class SysDingTalkSdkProperties {

    /**
     * 是否启用钉钉功能
     */
    private boolean enabled = false;

    /**
     * 扫码登录OAuth固定回调地址，必须与钉钉后台登记一致
     */
    private String loginRedirectUri;

    /**
     * OAuth授权页地址
     */
    private String oauthAuthorizeUrl = "https://login.dingtalk.com/oauth2/auth";

    /**
     * 企业AccessToken缓存安全窗口(秒)，提前失效
     */
    private int tokenSafetyMargin = 300;

    /**
     * Token缓存随机抖动最大值(秒)
     */
    private int tokenJitterMax = 60;

    /**
     * OAuth state有效期(秒)
     */
    private int oauthStateTtl = 300;

    /**
     * 登录结果票据有效期(秒)
     */
    private int loginResultTtl = 60;
}
