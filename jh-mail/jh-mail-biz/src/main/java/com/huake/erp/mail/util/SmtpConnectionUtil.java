package com.huake.erp.mail.util;

import cn.hutool.extra.mail.MailAccount;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.error.MailErrorCode;
import com.sun.mail.util.MailConnectException;
import lombok.extern.slf4j.Slf4j;

import javax.mail.AuthenticationFailedException;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/**
 * 邮箱smtp服务器连接测试工具类
 *
 * @author xiaokang
 * @since 2025-07-02
 */
@Slf4j
public class SmtpConnectionUtil {

    public static void testConnection(MailAccount mailAccount) {
        testConnection(mailAccount, 0);
    }

    /**
     * 测试SMTP连接（支持重试）
     *
     * @param mailAccount         邮箱账号
     * @param retryCount          重试次数
     */
    public static void testConnection(MailAccount mailAccount, int retryCount) {
        int currentAttempt = 0;
        ServiceException lastException = null;

        while (currentAttempt <= retryCount) {
            try {
                attemptConnection(mailAccount, currentAttempt);
                return; // 连接成功，退出方法
            } catch (ServiceException e) {
                lastException = e;
                currentAttempt++;

                // 如果是认证失败，不进行重试
                if (MailErrorCode.MAIL_AUTH_ERROR.equals(e.getResultCode())) {
                    log.error("{} 认证失败，不进行重试", mailAccount.getFrom());
                    throw e;
                }
            }
        }

        log.error("{} 连接失败，已重试{}次", mailAccount.getFrom(), currentAttempt);
        throw lastException != null ? lastException : new ServiceException(MailErrorCode.MAIL_SMTP_CONNECTION_ERROR);
    }

    /**
     * 尝试连接SMTP服务器
     *
     * @param mailAccount   邮箱账号
     * @param attemptNumber 尝试次数
     */
    private static void attemptConnection(MailAccount mailAccount, int attemptNumber) {
        Session session = Session.getInstance(MailSessionUtil.getSmtpProperties(mailAccount));
        session.setDebug(false); // 启用调试模式查看详细通信过程
        try (Transport transport = session.getTransport("smtp")) {
            log.info("第{}次尝试连接 SMTP 服务器：{}:{}", attemptNumber + 1, mailAccount.getHost(), mailAccount.getPort());
            long startTime = System.currentTimeMillis();
            transport.connect(mailAccount.getHost(), mailAccount.getFrom(), mailAccount.getPass());
            long elapsedTime = System.currentTimeMillis() - startTime;
            log.info("{} 连接成功！耗时：{}ms", mailAccount.getFrom(), elapsedTime);
        } catch (AuthenticationFailedException e) {
            log.error("{} 认证失败：用户名或密码错误", mailAccount.getFrom());
            throw new ServiceException(MailErrorCode.MAIL_AUTH_ERROR);
        } catch (MessagingException e) {
            Throwable cause = e.getNextException();
            if (cause instanceof javax.net.ssl.SSLHandshakeException) {
                log.error("{} SSL握手失败：端口配置错误（非SSL端口）或服务器证书问题！", mailAccount.getFrom());
            } else if (cause instanceof SocketTimeoutException) {
                throw new ServiceException(MailErrorCode.MAIL_SEND_UNKNOWN_PORT_ERROR);
            } else if (cause instanceof UnknownHostException) {
                throw new ServiceException(MailErrorCode.MAIL_SEND_UNKNOWN_HOST_ERROR);
            }
            log.error("SMTP连接失败 host: {} port: {} user: {} pass: {}", mailAccount.getHost(), mailAccount.getPort(), mailAccount.getUser(), mailAccount.getPass(), e);
            throw new ServiceException(MailErrorCode.MAIL_SMTP_CONNECTION_ERROR);
        } catch (Exception e) {
            if (e.getCause() instanceof MailConnectException mailConnectException) {
                if ((mailConnectException.getNextException() instanceof UnknownHostException)) {
                    throw new ServiceException(MailErrorCode.MAIL_SEND_UNKNOWN_HOST_ERROR);
                }
                if ((mailConnectException.getNextException() instanceof SocketTimeoutException)) {
                    throw new ServiceException(MailErrorCode.MAIL_SEND_CONNECT_TIMEOUT_ERROR);
                }
            }
            if (e.getMessage().contains("Could not connect to SMTP host")) {
                throw new ServiceException(MailErrorCode.MAIL_SEND_UNKNOWN_PORT_ERROR);
            }
            throw new ServiceException(MailErrorCode.MAIL_SMTP_CONNECTION_ERROR);
        }
    }

    /**
     * 获取重试延迟时间（指数退避策略）
     *
     * @param attemptNumber 尝试次数
     * @return 延迟时间（毫秒）
     */
    private static long getRetryDelay(int attemptNumber) {
        // 指数退避：1s, 2s, 4s, 8s...
        return Math.min(1000L * (1L << (attemptNumber - 1)), 30000L); // 最大延迟30秒
    }

}
