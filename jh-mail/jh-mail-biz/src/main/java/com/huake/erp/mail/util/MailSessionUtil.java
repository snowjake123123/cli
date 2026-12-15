package com.huake.erp.mail.util;

import cn.hutool.extra.mail.MailAccount;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.IMAPConstant;
import com.huake.erp.mail.constants.POP3Constant;
import com.huake.erp.mail.api.enums.MailReceiveProtocolEnum;
import com.huake.erp.mail.api.enums.MailSmtpSslEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.service.ProxyService;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;

import java.util.Properties;

/**
 * 邮件配置读取
 *
 * @author xiaokang
 * @since 2023-02-02
 */
public final class MailSessionUtil {


    private MailSessionUtil() {
    }

    /**
     * 邮件配置
     *
     * @return 邮件配置
     */
    public static Properties getProps(MailAuthInfo authInfo) {
        String protocol = authInfo.getProtocol();
        if (MailReceiveProtocolEnum.IMAP.getKey().equalsIgnoreCase(protocol) || MailReceiveProtocolEnum.IMAPS.getKey().equalsIgnoreCase(protocol)) {
            return getImapProperties(authInfo);
        } else if (MailReceiveProtocolEnum.POP3.getKey().equalsIgnoreCase(protocol)) {
            return getPop3Properties(authInfo);
        } else if (MailReceiveProtocolEnum.EXCHANGE.getKey().equalsIgnoreCase(protocol)) {
            throw new ServiceException(MailErrorCode.E60517);
        } else {
            throw new ServiceException(MailErrorCode.E60518, protocol);
        }
    }

    /**
     * 邮件smtp配置
     *
     * @return 邮件配置
     */
    public static Properties getSmtpProperties(MailAccount authInfo) {
        Properties properties = new Properties();
        properties.putAll(ProxyService.getProxyProperties(authInfo.getHost(), "smtp"));
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.host", authInfo.getHost());
        properties.put("mail.smtp.port", authInfo.getPort());
        // 根据端口自动选择协议
        if (authInfo.getPort() == 465) {
            properties.put("mail.smtp.ssl.enable", "true");
        } else if (authInfo.getPort() == 587) {
            // STARTTLS连接
            properties.put("mail.smtp.starttls.enable", "true");
        }

        // 连接超时设置
        properties.put("mail.smtp.connectiontimeout", "30000");
        properties.put("mail.smtp.timeout", "5000");

        // 可选的调试模式
        properties.put("mail.debug", "false");
        return properties;
    }


    private static Properties getImapProperties(MailAuthInfo authInfo) {
        Properties props = new Properties();
        props.putAll(ProxyService.getProxyProperties(authInfo));
        String protocol = authInfo.getProtocol();
        authInfo.setProtocol(protocol);
        props.setProperty(IMAPConstant.PROPS_HOST, authInfo.getHost());
        props.setProperty(IMAPConstant.PROPS_PORT, String.valueOf(authInfo.getPort()));
        props.setProperty(IMAPConstant.PROPS_PROTOCOL, authInfo.getProtocol());
        props.setProperty("mail.user", authInfo.getUser());
        props.setProperty("mail.imap.timeout", "600000");
        //邮件附件解析慢问题优化 true的时候解析巨慢
        props.setProperty("mail.imap.partialfetch", "false");
        props.put("mail.debug", "false");

        props.put("mail.imap.connectiontimeout", "600000");
        props.put("mail.imap.minidletime", "3000");
        props.put("mail.imaps.minidletime", "3000");
        props.setProperty("mail.imap.usesocketchannels", "true");
        props.setProperty("mail.imaps.usesocketchannels", "true");
        props.setProperty("mail.default.encoding", "UTF-8");

        // 是否开启了加密ssl
        if (Boolean.TRUE.equals(authInfo.getImapEnableSsl())) {
            props.setProperty("mail.imaps.partialfetch", "false");
            props.put("mail.imap.ssl.enable", "true");
            props.put("mail.imap.ssl.trust", "*");
        }
        return props;
    }


    private static Properties getPop3Properties(MailAuthInfo authInfo) {
        Properties props = new Properties();
        props.putAll(ProxyService.getProxyProperties(authInfo));
        props.setProperty(POP3Constant.PROPS_HOST, authInfo.getHost());
        props.setProperty(POP3Constant.PROPS_PORT, String.valueOf(authInfo.getPort()));
        props.setProperty("mail.store.protocol", authInfo.getProtocol());
        props.setProperty("mail.user", authInfo.getUser());
        props.setProperty("mail.pop3.connectiontimeout", "600000");
        props.setProperty("mail.default.encoding", "UTF-8");

        props.put("mail.pop3.timeout", "600000");
        props.put("mail.pop3.host", authInfo.getHost());
        props.setProperty("mail.pop3.port", String.valueOf(authInfo.getPort()));
        return props;
    }


    /**
     * convert
     *
     * @param accountVo 邮箱账号信息
     * @return #{@link MailAuthInfo}
     */
    public static MailAuthInfo convert(MailAccountVo accountVo, HuakePasswordEncoder passwordEncoder) {
        MailAuthInfo mailAuthInfo = new MailAuthInfo();
        String mailProtocol = accountVo.getMailProtocol();
        mailAuthInfo.setAccountId(accountVo.getAccountId());
        mailAuthInfo.setTenantId(accountVo.getTenantId());
        mailAuthInfo.setOrgId(accountVo.getOrgId());
        mailAuthInfo.setUserId(accountVo.getUserId());
        mailAuthInfo.setProtocol(mailProtocol);
        mailAuthInfo.setHost(accountVo.getReceiveHost());
        mailAuthInfo.setPort(accountVo.getReceivePort());
        mailAuthInfo.setUser(accountVo.getAccountNo());
        String accountPass = accountVo.getAccountPass();
        mailAuthInfo.setAuthCode(passwordEncoder.decode(accountPass));
        mailAuthInfo.setCreateTime(accountVo.getCreateTime());
        mailAuthInfo.setJunkSwitch(accountVo.getJunkSwitch());
        mailAuthInfo.setMailFolders(accountVo.getAllMailFolders());

        // 是否启用ssl
        mailAuthInfo.setImapEnableSsl(accountVo.getImapEnableSsl());
        mailAuthInfo.setPopEnableSsl(accountVo.getPopEnableSsl());
        mailAuthInfo.setSmtpEnableSsl(accountVo.getSmtpEnableSsl());
        if (Boolean.TRUE.equals(accountVo.getSmtpEnableSsl())) {
            if (MailSmtpSslEnum.SSL.getValue().equals(accountVo.getSmtpSslType())) {
                mailAuthInfo.setSmtpEnableSsl(true);
            }
            if (MailSmtpSslEnum.STARTTLS.getValue().equals(accountVo.getSmtpSslType())) {
                mailAuthInfo.setStarttlsEnable(true);
            }
        }
        return mailAuthInfo;
    }

}
