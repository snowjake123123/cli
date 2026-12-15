package com.huake.erp.mail.util;

/**
 * 邮箱术语
 *
 * @author xiaokang
 * @since 2023-09-02
 */
public final class MailTermConstants {

    public static final String MAIL_PROTOCOL = "mail.transport.protocol";
    public static final String SMTP_HOST = "mail.smtp.host";
    public static final String SMTP_PORT = "mail.smtp.port";
    public static final String SMTP_AUTH = "mail.smtp.auth";
    public static final String SMTP_TIMEOUT = "mail.smtp.timeout";
    public static final String SMTP_CONNECTION_TIMEOUT = "mail.smtp.connectiontimeout";
    public static final String SMTP_WRITE_TIMEOUT = "mail.smtp.writetimeout";

    // SSL
    public static final String STARTTLS_ENABLE = "mail.smtp.starttls.enable";
    public static final String SSL_ENABLE = "mail.smtp.ssl.enable";
    public static final String SSL_PROTOCOLS = "mail.smtp.ssl.protocols";
    public static final String SOCKET_FACTORY = "mail.smtp.socketFactory.class";
    public static final String SOCKET_FACTORY_FALLBACK = "mail.smtp.socketFactory.fallback";
    public static final String SOCKET_FACTORY_PORT = "smtp.socketFactory.port";

    public static final String SPLIT_LONG_PARAMS = "mail.mime.splitlongparameters";

    public static final String MAIL_DEBUG = "mail.debug";


    private MailTermConstants() {
    }
}
