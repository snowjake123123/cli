package com.huake.erp.mail.enums;

/**
 * 低优先级邮件暂缓发送原因。
 *
 * @author Codex
 * @since 2026-07-16
 */
public enum MailSendAdmissionReason {

    NONE,
    LOW_CONCURRENCY_LIMIT,
    WARMING_UP,
    ATTEMPT_WINDOW_LIMIT,
    TOKEN_BUCKET_EMPTY,
    CPU_OVERLOADED,
    HEAP_OVERLOADED,
    CONTAINER_MEMORY_OVERLOADED
}
