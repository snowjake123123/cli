package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail活动状态枚举
 *
 * @author lwk
 * @since 2025-03-16
 */
@Getter
@AllArgsConstructor
public enum EdmUmailCampaignStatusEnum {

    DRAFT(0, "草稿"),
    SENDING(1, "发送中"),
    PAUSED(2, "已暂停"),
    FINISHED(3, "已结束");

    private final Integer key;
    private final String desc;

    public static EdmUmailCampaignStatusEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailCampaignStatusEnum e : values()) {
            if (e.getKey().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
