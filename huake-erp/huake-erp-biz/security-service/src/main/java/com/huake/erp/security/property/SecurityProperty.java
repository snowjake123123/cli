package com.huake.erp.security.property;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * spring security 自定义属性配置类
 *
 * @author Liuzy
 * @since 2022-11-15
 */
@Configuration
@ConfigurationProperties(prefix = "security")
@EnableConfigurationProperties
public class SecurityProperty {

    /**
     * 是否启用基于 URL(request_path) 的接口级权限校验。
     * true=启用：按 sys_menu.request_path 匹配 URL 后校验菜单权限码；
     * false=关闭：不按 request_path 校验，所有接口仅要求登录（等同 request_path 全空时的行为）。
     * 默认 true，保持原有行为；需要关闭时配置 security.url-permission-enabled=false。
     */
    private boolean urlPermissionEnabled = false;

    private Rsa rsa;


    public boolean isUrlPermissionEnabled() {
        return urlPermissionEnabled;
    }

    public void setUrlPermissionEnabled(boolean urlPermissionEnabled) {
        this.urlPermissionEnabled = urlPermissionEnabled;
    }

    public Rsa getRsa() {
        return rsa;
    }

    public void setRsa(Rsa rsa) {
        this.rsa = rsa;
    }


    public static class Swagger {
        private String token;

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }
    }

    public static class Rsa {
        private String privateKey;
        private String publicKey;

        public String getPublicKey() {
            return publicKey;
        }

        public void setPublicKey(String publicKey) {
            this.publicKey = publicKey;
        }

        public String getPrivateKey() {
            return privateKey;
        }

        public void setPrivateKey(String privateKey) {
            this.privateKey = privateKey;
        }
    }

}
