package com.huake.erp.job.enums;

import lombok.Getter;

/** 调度过期策略
 * @author xuxueli 2020-10-29 21:11:23
 * @date 2024/10/11
 */
@Getter
public enum XxlJobMisfireStrategyEnum {
    DO_NOTHING("忽略"),

    /**
     * fire once now
     */
    FIRE_ONCE_NOW("立即执行一次");

    private String title;

    XxlJobMisfireStrategyEnum(String title) {
        this.title = title;
    }

    public static XxlJobMisfireStrategyEnum match(String name, XxlJobMisfireStrategyEnum defaultItem) {
        for (XxlJobMisfireStrategyEnum item : XxlJobMisfireStrategyEnum.values()) {
            if (item.name().equals(name)) {
                return item;
            }
        }
        return defaultItem;
    }
}
