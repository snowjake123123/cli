package com.huake.erp.system.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统主题枚举
 * @author 杨海生
 * @since 2025-7-21
 */
@Getter
@AllArgsConstructor
public enum SystemTopicEnum {

    /**
     * ERP系统主题
     */
    SYSTEM_TOPIC("SYSTEM_TOPIC", "系统主题");

    /**
     * 主题名称
     */
    private final String topicName;

    /**
     * 主题描述
     */
    private final String description;
}
