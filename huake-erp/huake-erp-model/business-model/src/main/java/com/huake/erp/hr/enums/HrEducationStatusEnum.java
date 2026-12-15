package com.huake.erp.hr.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author jiangzc
 * @since 2026-04-09
 */

@Getter
@AllArgsConstructor
public enum HrEducationStatusEnum {

    GRADUATED(1, "毕业"),
    COMPLETED(2, "结业"),
    STUDIED_BUT_NOT_GRADUATED(3, "肄业");

    private final Integer code;
    private final String desc;

    /**
     * 根据code获取枚举
     */
    public static HrEducationStatusEnum getByCode(Integer code) {
        for (HrEducationStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 根据描述获取枚举
     */
    public static HrEducationStatusEnum getByDesc(String desc) {
        for (HrEducationStatusEnum e : values()) {
            if (e.desc.equals(desc)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 判断code是否存在
     */
    public static boolean existsCode(Integer code) {
        return getByCode(code) != null;
    }

}
