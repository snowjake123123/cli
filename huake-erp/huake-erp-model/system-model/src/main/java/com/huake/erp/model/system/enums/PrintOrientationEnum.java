package com.huake.erp.model.system.enums;

import lombok.Getter;

/**
 * 打印方向枚举
 *
 * @author heyangyang
 * @since 2026-05-29
 */
@Getter
public enum PrintOrientationEnum {

    PORTRAIT(1, "竖排"),
    LANDSCAPE(2, "横排");

    /**
     * 打印方向值
     */
    private Integer value;

    /**
     * 打印方向描述
     */
    private String desc;

    PrintOrientationEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 判断是否为横排打印
     *
     * @param value 打印方向值
     * @return true=横排
     */
    public static boolean isLandscape(Integer value) {
        return LANDSCAPE.getValue().equals(value);
    }
}
