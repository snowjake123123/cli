package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail活动任务结算状态
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Getter
@AllArgsConstructor
public enum EdmUmailCampaignTaskBillingStatusEnum {

    PENDING(0, "待结算"),
    SETTLED(1, "已结算"),
    FROZEN(2, "已冻结");

    private final Integer key;
    private final String desc;
}
