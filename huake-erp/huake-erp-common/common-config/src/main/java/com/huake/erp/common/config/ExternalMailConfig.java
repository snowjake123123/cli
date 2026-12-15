package com.huake.erp.common.config;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * @author xiaokang
 * @since 2023-11-24
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "mail.notify.external")
public class ExternalMailConfig {

    /**
     * 邮箱用户名
     */
    private String username;

    /**
     * 发件邮箱账号
     */
    private String from;

    /**
     * 邮箱密码
     */
    private String password;

    /**
     * 邮箱SMTP服务器地址
     */
    private String smtpHost;

    /**
     * 邮箱SMTP服务器端口
     */
    private int smtpPort;

    /**
     * 是否启用认证
     */
    private Boolean auth;

    /**
     * 是否启用SSL
     */
    private Boolean useSsl;

    /**
     * SSL协议类型
     */
    private String sslType;

    /**
     * 回复地址
     */
    private String replayTo;

    public String decodePassword(HuakePasswordEncoder passwordEncoder) {
        if (StrUtil.isBlank(password)) {
            return password;
        }
        return passwordEncoder.decode(password);
    }

    public String getAccount() {
        return from;
    }

    public String getHost() {
        return smtpHost;
    }

    public Integer getPort() {
        return smtpPort;
    }
}
