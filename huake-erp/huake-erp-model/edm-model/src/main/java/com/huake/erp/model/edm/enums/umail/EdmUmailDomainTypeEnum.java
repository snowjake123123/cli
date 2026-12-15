package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail域名类型枚举
 *
 * @author 杨海生
 * @since 2026-04-02
 */
@Getter
@AllArgsConstructor
public enum EdmUmailDomainTypeEnum {

    SYSTEM(1, "系统域名"),
    CUSTOM(2, "自定义域名");

    private final Integer key;
    private final String desc;

    public static EdmUmailDomainTypeEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailDomainTypeEnum value : values()) {
            if (value.getKey().equals(key)) {
                return value;
            }
        }
        return null;
    }
}
