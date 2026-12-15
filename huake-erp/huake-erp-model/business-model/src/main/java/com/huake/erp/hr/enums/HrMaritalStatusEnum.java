package com.huake.erp.hr.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
/**
 * 婚姻状况枚举
 * @author jiangzc
 * @since 2026-04-09
 */

@Getter
@AllArgsConstructor
public enum HrMaritalStatusEnum {

    UNMARRIED(1, "未婚"),
    MARRIED(2, "已婚"),
    DIVORCED(3, "离异"),
    WIDOWED(4, "丧偶");

    private final Integer code;
    private final String desc;

    /**
     * 根据code获取枚举
     */
    public static HrMaritalStatusEnum getByCode(Integer code) {
        for (HrMaritalStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 根据描述获取枚举
     */
    public static HrMaritalStatusEnum getByDesc(String desc) {
        for (HrMaritalStatusEnum e : values()) {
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
