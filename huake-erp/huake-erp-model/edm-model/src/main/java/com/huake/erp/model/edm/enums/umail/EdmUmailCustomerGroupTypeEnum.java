package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail客群类型枚举
 *
 * @author lwk
 * @since 2025-03-16
 */
@Getter
@AllArgsConstructor
public enum EdmUmailCustomerGroupTypeEnum {

    STATIC(1, "静态客群"),
    DYNAMIC(2, "动态客群");

    private final Integer key;
    private final String desc;

    public static EdmUmailCustomerGroupTypeEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailCustomerGroupTypeEnum e : values()) {
            if (e.getKey().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
