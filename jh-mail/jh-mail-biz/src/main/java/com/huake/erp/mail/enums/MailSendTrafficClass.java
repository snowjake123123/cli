package com.huake.erp.mail.enums;

/**
 * 邮件发送流量分类。
 *
 * @author Codex
 * @since 2026-07-16
 */
public enum MailSendTrafficClass {

    /** 用户触发的普通邮件，始终优先，不受低优先级准入限制。 */
    HIGH,

    /** 群发单显邮件，受 Pod 本地容量保护。 */
    LOW,

    /** EDM、系统告警等内部直发流量，仅观测活跃数。 */
    BYPASS;

    /**
     * 空值按普通邮件处理，避免旧调用方被误降级。
     *
     * @param trafficClass 流量分类
     * @return 非空流量分类
     */
    public static MailSendTrafficClass defaultHigh(MailSendTrafficClass trafficClass) {
        return trafficClass == null ? HIGH : trafficClass;
    }
}
