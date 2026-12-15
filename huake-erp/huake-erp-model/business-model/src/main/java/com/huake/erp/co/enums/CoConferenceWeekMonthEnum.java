package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-02
 */
@Getter
@AllArgsConstructor
public enum CoConferenceWeekMonthEnum {

    /**
     * 参会人员或参会部门类型枚举
     */
    WEEK(0, "周"),
    MONTH(1, "月");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceWeekMonthEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
