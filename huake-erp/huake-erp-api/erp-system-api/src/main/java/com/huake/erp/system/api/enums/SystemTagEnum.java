package com.huake.erp.system.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统标签枚举
 * @author 杨海生
 * @since 2025-7-21
 */
@Getter
@AllArgsConstructor
public enum SystemTagEnum {

    /**
     * CRM跟进通用服务标签
     */
    CRM_FOLLOWED_UP_COMMON_SERVICE("CrmFollowedUpCommonService", "CRM跟进通用服务");

    /**
     * 标签名称
     */
    private final String tagName;

    /**
     * 标签描述
     */
    private final String description;

    /**
     * 根据标签名称获取枚举
     * @param tagName 标签名称
     * @return 系统标签枚举
     */
    public static SystemTagEnum getByTagName(String tagName) {
        for (SystemTagEnum tagEnum : values()) {
            if (tagEnum.getTagName().equals(tagName)) {
                return tagEnum;
            }
        }
        return null;
    }
}
