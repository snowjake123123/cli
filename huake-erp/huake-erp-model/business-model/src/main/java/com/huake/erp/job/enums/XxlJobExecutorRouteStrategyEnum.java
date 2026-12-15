package com.huake.erp.job.enums;

import lombok.Getter;

/**
 * 执行器路由策略
 *
 * @author Created by xuxueli on 17/3/10.
 * @date 2024/10/11
 */
@Getter
public enum XxlJobExecutorRouteStrategyEnum {
    FIRST("第一个"),
    LAST("最后一个"),
    ROUND("轮询"),
    RANDOM("随机"),
    CONSISTENT_HASH("一致性HASH"),
    LEAST_FREQUENTLY_USED("最不经常使用"),
    LEAST_RECENTLY_USED("最近最久未使用"),
    FAILOVER("故障转移"),
    BUSYOVER("忙碌转移"),
    SHARDING_BROADCAST("分片广播");

    XxlJobExecutorRouteStrategyEnum(String title) {
        this.title = title;
    }

    private String title;

    public static XxlJobExecutorRouteStrategyEnum match(String name, XxlJobExecutorRouteStrategyEnum defaultItem) {
        if (name != null) {
            for (XxlJobExecutorRouteStrategyEnum item : XxlJobExecutorRouteStrategyEnum.values()) {
                if (item.name().equals(name)) {
                    return item;
                }
            }
        }
        return defaultItem;
    }
}
