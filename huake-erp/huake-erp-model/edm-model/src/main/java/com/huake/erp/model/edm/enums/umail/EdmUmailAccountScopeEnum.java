package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail账号范围枚举
 *
 * @author 杨海生
 * @since 2026-04-08
 */
@Getter
@AllArgsConstructor
public enum EdmUmailAccountScopeEnum {

    ALL(1, "所有账号"),
    SPECIFIED(2, "指定账号");

    private final Integer key;
    private final String desc;

    public static EdmUmailAccountScopeEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailAccountScopeEnum value : values()) {
            if (value.getKey().equals(key)) {
                return value;
            }
        }
        return null;
    }
}
