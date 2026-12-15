package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 性别枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-19
 */
@Getter
@AllArgsConstructor
public enum GenderTypeEnum {

    /**
     * 性别
     */
    MAN(0, "男"),
    WOMAN(1, "女"),
    UN_KNOW(2, "未知");

    private final Integer val;

    private final String desc;

    public static String getDescByVal(Integer val) {
        for (GenderTypeEnum e : values()) {
            if (e.getVal().equals(val)) {
                return e.getDesc();
            }
        }
        return null;
    }

}
