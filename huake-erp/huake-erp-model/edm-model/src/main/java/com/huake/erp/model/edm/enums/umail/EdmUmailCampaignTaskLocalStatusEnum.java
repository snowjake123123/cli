package com.huake.erp.model.edm.enums.umail;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * UMail活动本地任务状态枚举
 *
 * @author 杨海生
 * @since 2026-04-03
 */
public enum EdmUmailCampaignTaskLocalStatusEnum {

    WAITING(0, "待本地处理"),
    PROCESSING(1, "本地处理中"),
    PAUSED(2, "本地已暂停"),
    DONE(3, "本地处理完成"),
    STOPPED(4, "本地已终止");

    private final int key;
    private final String desc;

    EdmUmailCampaignTaskLocalStatusEnum(int key, String desc) {
        this.key = key;
        this.desc = desc;
    }

    public int getKey() {
        return key;
    }

    public String getDesc() {
        return desc;
    }

    private static final Map<Integer, EdmUmailCampaignTaskLocalStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(EdmUmailCampaignTaskLocalStatusEnum::getKey, item -> item));

    public static EdmUmailCampaignTaskLocalStatusEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        return KEY_MAP.get(key);
    }
}
