package com.huake.erp.job.enums;

import lombok.Getter;

/**
 * Created by xuxueli on 17/4/26.
 * xxljob调度类型
 *
 * @author lwk
 * @date 2024/10/10
 */
@Getter
public enum XxlJobScheduleTypeEnum {

    NONE("无"),
    CRON("CRON"),
    FIX_RATE("固定速度");

    private String title;

    XxlJobScheduleTypeEnum(String title) {
        this.title = title;
    }

    public static XxlJobScheduleTypeEnum match(String name, XxlJobScheduleTypeEnum defaultItem) {
        for (XxlJobScheduleTypeEnum item : XxlJobScheduleTypeEnum.values()) {
            if (item.name().equals(name)) {
                return item;
            }
        }
        return defaultItem;
    }

}
