package com.huake.erp.model.edm.enums.umail;

/**
 * UMail活动本地分发结果枚举
 *
 * @author 杨海生
 * @since 2026-04-07
 */
public enum EdmUmailCampaignDispatchResultEnum {

    DISPATCHED,
    SKIPPED,
    RATE_LIMIT_EXHAUSTED,
    NO_PENDING_TASK
}
