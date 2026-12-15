package com.huake.erp.hr.enums.scheme;

import lombok.Getter;

/**
 * 考核类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-07
 */
@Getter
public enum PerfSchemeExamineTypeEnum {

    POST(1, "岗位考核"),
    DEPT(2, "部门考核"),
    EMPLOYEE(3, "员工考核");

    private final Integer val;

    private final String desc;

    PerfSchemeExamineTypeEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

}
