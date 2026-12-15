package com.huake.erp.mail.exception;

/**
 * 已证明邮件未被 SMTP 服务端受理、允许在当前收件人发送链内有限重试的异常。
 */
public class MailSendRetryableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MailSendRetryableException(String message, Throwable cause) {
        super(message, cause);
    }
}
