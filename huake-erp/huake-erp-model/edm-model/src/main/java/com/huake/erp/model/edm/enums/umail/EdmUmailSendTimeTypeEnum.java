package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail发送时间类型枚举
 *
 * @author lwk
 * @since 2025-03-16
 */
@Getter
@AllArgsConstructor
public enum EdmUmailSendTimeTypeEnum {

    IMMEDIATE(1, "立即发送"),
    SCHEDULED(2, "定时发送"),
    DELAY(3, "延迟发送");

    private final Integer key;
    private final String desc;

    public static EdmUmailSendTimeTypeEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailSendTimeTypeEnum e : values()) {
            if (e.getKey().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
