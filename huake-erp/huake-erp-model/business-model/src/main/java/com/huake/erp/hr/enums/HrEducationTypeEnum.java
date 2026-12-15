package com.huake.erp.hr.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 学历类型
 * @author jiangzc
 * @since 2026-04-09
 */
@Getter
@AllArgsConstructor
public enum HrEducationTypeEnum {

    /**
     * 学历类型
     */
    FULL_TIME(1, "普通全日制"),
    ADULT_HIGHER_EDUCATION(2, "成人高等教育"),
    SELF_TAUGHT_EXAM(3, "自学考试"),
    ONLINE_EDUCATION(4, "网络教育"),
    OPEN_EDUCATION(5, "开放教育");

    private final Integer code;
    private final String desc;

    /**
     * 根据code获取枚举
     */
    public static HrEducationTypeEnum getByCode(Integer code) {
        for (HrEducationTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 根据描述获取枚举
     */
    public static HrEducationTypeEnum getByDesc(String desc) {
        for (HrEducationTypeEnum e : values()) {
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
