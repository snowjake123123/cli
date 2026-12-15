package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 单批次考勤导入类型。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportTypeEnum {
    DAILY(1, "每日统计"),
    LEAVE(2, "请假"),
    OVERTIME(3, "加班"),
    TRAVEL(4, "出差"),
    OUT(5, "外出");

    private final Integer code;
    private final String name;

    /**
     * 按编码获取类型。
     *
     * @param code 类型编码
     * @return 导入类型
     */
    public static HrAttImportTypeEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }
}
