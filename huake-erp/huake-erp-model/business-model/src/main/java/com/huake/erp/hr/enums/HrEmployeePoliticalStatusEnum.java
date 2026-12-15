package com.huake.erp.hr.enums;

/**
 * 政治面貌枚举
 * @author jiangzc
 * @since 2026-04-09
 */

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 */
@Getter
@AllArgsConstructor
public enum HrEmployeePoliticalStatusEnum {
    CPC_MEMBER(1, "中共党员"),
    CPC_PROBATIONARY_MEMBER(2, "中共预备党员"),
    YOUTH_LEAGUE_MEMBER(3, "共青团员"),
    DEMOCRATIC_PARTY(4, "民主党派"),
    NON_PARTY_PEOPLE(5, "无党派人士"),
    MASSES(6, "群众");

    private final Integer code;
    private final String desc;

    /**
     * 根据code获取枚举
     */
    public static HrEmployeePoliticalStatusEnum getByCode(Integer code) {
        for (HrEmployeePoliticalStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 根据描述获取枚举
     */
    public static HrEmployeePoliticalStatusEnum getByDesc(String desc) {
        for (HrEmployeePoliticalStatusEnum e : values()) {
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
