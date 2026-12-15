package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 考勤文件导入来源。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportSourceEnum {
    DING_TALK(1, "钉钉", HrAttSourceEnum.DING_TALK),
    TEMPLATE(2, "久火模板", HrAttSourceEnum.TEMPLATE);

    private final Integer code;
    private final String name;
    private final HrAttSourceEnum dataSource;

    /**
     * 按编码获取导入来源。
     *
     * @param code 来源编码
     * @return 导入来源
     */
    public static HrAttImportSourceEnum getByCode(Integer code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst().orElse(null);
    }
}
