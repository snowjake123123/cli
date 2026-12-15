package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail活动操作类型枚举
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Getter
@AllArgsConstructor
public enum EdmUmailCampaignOperateEnum {

    START(1, "启动", null),
    PAUSE(2, "暂停", EdmUmailCampaignStatusEnum.PAUSED.getKey()),
    RESUME(3, "恢复", EdmUmailCampaignStatusEnum.SENDING.getKey()),
    STOP(4, "停止", EdmUmailCampaignStatusEnum.FINISHED.getKey());

    private final Integer key;
    private final String desc;
    private final Integer targetStatus;

    public static EdmUmailCampaignOperateEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailCampaignOperateEnum value : values()) {
            if (value.getKey().equals(key)) {
                return value;
            }
        }
        return null;
    }
}
