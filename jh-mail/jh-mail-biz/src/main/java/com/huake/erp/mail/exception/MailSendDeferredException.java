package com.huake.erp.mail.exception;

import com.huake.erp.mail.enums.MailSendAdmissionReason;
import lombok.Getter;

/**
 * LOW 邮件因 Pod 容量保护被暂缓。
 * <p>
 * 该异常表示“本次没有触碰 SMTP”，调度器应持久化下一次执行时间，而不是记为发送失败。
 *
 * @author Codex
 * @since 2026-07-16
 */
@Getter
public class MailSendDeferredException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final MailSendAdmissionReason reason;
    private final long retryAfterMillis;

    public MailSendDeferredException(MailSendAdmissionReason reason, long retryAfterMillis) {
        super("LOW邮件暂缓发送，reason=" + reason + ", retryAfterMillis=" + retryAfterMillis);
        this.reason = reason;
        this.retryAfterMillis = retryAfterMillis;
    }
}
