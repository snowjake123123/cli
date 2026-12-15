package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * UMail是否开关枚举
 *
 * @author 杨海生
 * @since 2026-04-09
 */
@Getter
@AllArgsConstructor
public enum EdmUmailYesNoEnum {

    NO(0, "否"),
    YES(1, "是");

    private final Integer key;
    private final String desc;

    public static EdmUmailYesNoEnum getByKey(Integer key) {
        if (key == null) {
            return null;
        }
        for (EdmUmailYesNoEnum value : values()) {
            if (value.getKey().equals(key)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 仅1视为是，其余值统一视为否
     */
    public static boolean isYes(Integer key) {
        return YES.getKey().equals(key);
    }

    /**
     * 开关字段统一归一化，避免业务层直接比较魔法数字
     */
    public static Integer normalize(Integer key) {
        return isYes(key) ? YES.getKey() : NO.getKey();
    }
}
