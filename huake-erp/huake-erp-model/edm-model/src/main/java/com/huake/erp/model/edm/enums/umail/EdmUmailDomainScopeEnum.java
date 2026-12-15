package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail域名范围枚举
 *
 * @author 杨海生
 * @since 2026-04-08
 */
@Getter
@AllArgsConstructor
public enum EdmUmailDomainScopeEnum {

    ALL(1, "所有域名"),
    SPECIFIED(2, "指定域名");

    private final Integer key;
    private final String desc;

    public static EdmUmailDomainScopeEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailDomainScopeEnum value : values()) {
            if (value.getKey().equals(key)) {
                return value;
            }
        }
        return null;
    }
}
