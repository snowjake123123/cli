package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考勤导入来源行解析结果。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttImportRowParseResultEnum {
    VALID(1, "有效"),
    EXCEPTION(2, "异常"),
    IGNORED(3, "忽略");

    private final Integer code;
    private final String name;

    /**
     * 按编码获取解析结果。
     *
     * @param code 结果编码
     * @return 解析结果
     */
    public static HrAttImportRowParseResultEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }
}
