package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 参会人员或参会部门类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-30
 */
@Getter
@AllArgsConstructor
public enum CoConferenceUserDeptTypeEnum {

    /**
     * 参会人员或参会部门类型枚举
     */
    DEPT(0, "部门"),
    USER(1, "用户");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceUserDeptTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
