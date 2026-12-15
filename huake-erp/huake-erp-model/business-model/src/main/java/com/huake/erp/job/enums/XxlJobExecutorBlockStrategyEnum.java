package com.huake.erp.job.enums;

import lombok.Getter;

@Getter
public enum XxlJobExecutorBlockStrategyEnum {
    SERIAL_EXECUTION("Serial execution"),
    DISCARD_LATER("Discard Later"),
    COVER_EARLY("Cover Early");

    private String title;

    XxlJobExecutorBlockStrategyEnum(String title) {
        this.title = title;
    }

    public static XxlJobExecutorBlockStrategyEnum match(String name, XxlJobExecutorBlockStrategyEnum defaultItem) {
        if (name != null) {
            for (XxlJobExecutorBlockStrategyEnum item : XxlJobExecutorBlockStrategyEnum.values()) {
                if (item.name().equals(name)) {
                    return item;
                }
            }
        }
        return defaultItem;
    }
}
