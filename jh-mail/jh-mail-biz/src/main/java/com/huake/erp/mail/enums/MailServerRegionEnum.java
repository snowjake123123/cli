package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 邮件服务器区域枚举
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@Getter
@AllArgsConstructor
public enum MailServerRegionEnum {

    /**
     * 国内
     */
    DOMESTIC("domestic", "国内"),

    /**
     * 国外
     */
    OVERSEAS("overseas", "国外");

    private final String code;
    private final String desc;

    /**
     * 根据代码获取枚举
     *
     * @param code 代码
     * @return 枚举
     */
    public static MailServerRegionEnum getByCode(String code) {
        for (MailServerRegionEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return DOMESTIC;
    }
}
