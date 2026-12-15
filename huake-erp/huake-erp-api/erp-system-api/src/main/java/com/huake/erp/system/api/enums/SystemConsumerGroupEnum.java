package com.huake.erp.system.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统消费组枚举
 * @author 杨海生
 * @since 2025-7-21
 */
@Getter
@AllArgsConstructor
public enum SystemConsumerGroupEnum {

    /**
     * CRM跟进通用服务消费组
     */
    SYSTEM_CONSUMER_GROUP("SYSTEM_CONSUMER_GROUP", "CRM跟进通用服务消费组");

    /**
     * 消费组名称
     */
    private final String groupName;

    /**
     * 消费组描述
     */
    private final String description;

    /**
     * 根据消费组名称获取枚举
     * @param groupName 消费组名称
     * @return 系统消费组枚举
     */
    public static SystemConsumerGroupEnum getByGroupName(String groupName) {
        for (SystemConsumerGroupEnum groupEnum : values()) {
            if (groupEnum.getGroupName().equals(groupName)) {
                return groupEnum;
            }
        }
        return null;
    }
}