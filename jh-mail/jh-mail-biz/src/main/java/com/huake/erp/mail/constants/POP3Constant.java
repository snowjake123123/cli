package com.huake.erp.mail.constants;

/**
 * imap 参数
 *
 * @author xiaokang
 * @since 2023-09-04
 */
public final class POP3Constant {

    public static final String PROPS_HOST = "mail.pop3s.host";
    public static final String PROPS_PORT = "mail.pop3s.port";
    public static final String PROPS_SSL = "mail.pop3s.ssl.enable";
    public static final String PROPS_AUTH = "mail.pop3s.auth";
    public static final String PROPS_SOCKS_PROXY_HOST = "mail.pop3s.socks.host";
    public static final String PROPS_SOCKS_PROXY_PORT = "mail.pop3s.socks.port";
    public static final String PROPS_HTTP_PROXY_HOST = "mail.pop3s.proxy.host";
    public static final String PROPS_HTTP_PROXY_PORT = "mail.pop3s.proxy.port";
    public static final String PROPS_HTTP_PROXY_USER = "mail.pop3s.proxy.user";
    public static final String PROPS_HTTP_PROXY_PASSWORD = "mail.pop3s.proxy.password";

    /**
     * POP3只能打开INBOX文件夹，也就是收件箱
     */
    public static final String FOLDER_INBOX = "INBOX";


    private POP3Constant() {
    }

}
