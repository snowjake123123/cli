package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail客群数据来源枚举
 *
 * @author lwk
 * @since 2025-03-16
 */
@Getter
@AllArgsConstructor
public enum EdmUmailCustomerSourceEnum {

    CUSTOMER(1, "客户"),
    CLUE(2, "线索"),
    MANUAL(3, "新增"),
    IMPORT(4, "导入"),
    CUSTOM(5, "自定义");

    private final Integer key;
    private final String desc;

    public static EdmUmailCustomerSourceEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailCustomerSourceEnum e : values()) {
            if (e.getKey().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
