package com.huake.erp.common.config;

import cn.hutool.extra.mail.MailAccount;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;

/**
 * 统一通知邮件账户配置
 */
public class NotifyMailAccount extends MailAccount {
    private static final String SSL_TLS = "SSL/TLS";
    private static final String STARTTLS = "STARTTLS";

    public NotifyMailAccount(ExternalMailConfig config, HuakePasswordEncoder passwordEncoder) {
        this(config, passwordEncoder, false, 0L);
    }

    public NotifyMailAccount(ExternalMailConfig config, HuakePasswordEncoder passwordEncoder, long connectionTimeout) {
        this(config, passwordEncoder, false, connectionTimeout);
    }

    public NotifyMailAccount(ExternalMailConfig config, HuakePasswordEncoder passwordEncoder, boolean debug, long connectionTimeout) {
        applyBaseConfig(config.getAuth(), config.getAccount(), config.decodePassword(passwordEncoder), config.getHost(), config.getPort(), config.getFrom());
        applyMailOptions(config.getUseSsl(), config.getSslType(), debug, connectionTimeout);
    }

    public NotifyMailAccount(InternalMailConfig config, HuakePasswordEncoder passwordEncoder) {
        this(config, passwordEncoder, false, 0L);
    }

    public NotifyMailAccount(InternalMailConfig config, HuakePasswordEncoder passwordEncoder, long connectionTimeout) {
        this(config, passwordEncoder, false, connectionTimeout);
    }

    public NotifyMailAccount(InternalMailConfig config, HuakePasswordEncoder passwordEncoder, boolean debug, long connectionTimeout) {
        applyBaseConfig(config.getAuth(), config.getAccount(), config.decodePassword(passwordEncoder), config.getHost(), config.getPort(), config.getFrom());
        applyMailOptions(config.getUseSsl(), config.getSslType(), debug, connectionTimeout);
    }

    private void applyBaseConfig(Boolean auth, String user, String pass, String host, Integer port, String from) {
        this.setAuth(Boolean.TRUE.equals(auth));
        this.setUser(user);
        this.setPass(pass);
        this.setHost(host);
        this.setPort(port);
        this.setFrom(from);
    }

    private void applyMailOptions(Boolean useSsl, String sslType, boolean debug, long connectionTimeout) {
        if (Boolean.TRUE.equals(useSsl)) {
            if (SSL_TLS.equals(sslType)) {
                this.setSslEnable(true);
            }
            if (STARTTLS.equals(sslType)) {
                this.setStarttlsEnable(true);
            }
        }
        this.setDebug(debug);
        if (connectionTimeout > 0) {
            this.setConnectionTimeout(connectionTimeout);
        }
    }
}
