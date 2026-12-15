package com.huake.erp.mail.service;

/**
 * 邮件结果或客户待跟进 Outbox 无法持久化时终止当前业务事务。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
final class MailFollowupOutboxException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    MailFollowupOutboxException(String message) {
        super(message);
    }
}
