package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail域名状态枚举
 *
 * @author lwk
 * @since 2025-03-16
 */
@Getter
@AllArgsConstructor
public enum EdmUmailDomainStatusEnum {

    PENDING(1, "待验证"),
    VERIFIED(2, "验证通过"),
    FAILED(3, "验证失败");

    private final Integer key;
    private final String desc;

    public static EdmUmailDomainStatusEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailDomainStatusEnum e : values()) {
            if (e.getKey().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
