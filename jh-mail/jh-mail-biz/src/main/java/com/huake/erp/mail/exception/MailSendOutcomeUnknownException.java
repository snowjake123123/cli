package com.huake.erp.mail.exception;

/**
 * SMTP 调用已经进入可能产生外部副作用的阶段，但客户端无法确认服务端是否受理。
 * 群发单显收到该异常后必须记为 UNKNOWN，禁止自动重发。
 */
public class MailSendOutcomeUnknownException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MailSendOutcomeUnknownException(String message, Throwable cause) {
        super(message, cause);
    }
}
