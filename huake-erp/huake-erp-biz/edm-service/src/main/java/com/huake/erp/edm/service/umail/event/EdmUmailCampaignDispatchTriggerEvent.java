package com.huake.erp.edm.service.umail.event;

import lombok.Getter;

/**
 * UMail活动本地分发触发事件
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Getter
public class EdmUmailCampaignDispatchTriggerEvent {

    public static final String SOURCE_START = "start";
    public static final String SOURCE_RESUME = "resume";
    public static final String SOURCE_STAT_SYNC = "stat-sync";
    public static final String SOURCE_SMART_OPTIMIZE = "smart-optimize";

    /**
     * 活动ID
     */
    private final Long campaignId;

    /**
     * 触发来源
     */
    private final String source;

    public EdmUmailCampaignDispatchTriggerEvent(Long campaignId, String source) {
        this.campaignId = campaignId;
        this.source = source;
    }
}
