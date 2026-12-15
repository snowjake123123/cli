package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 导入行最终结果类型。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@AllArgsConstructor
public enum HrAttImportResultTypeEnum {
    SUCCESS(1, "成功"),
    FAILED(2, "失败"),
    EXCEPTION(3, "异常"),
    IGNORED(4, "忽略");

    private final Integer code;
    private final String name;

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        for (HrAttImportResultTypeEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getName();
            }
        }
        return null;
    }
}
