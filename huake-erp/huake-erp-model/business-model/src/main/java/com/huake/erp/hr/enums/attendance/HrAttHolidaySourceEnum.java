package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节假日来源枚举。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttHolidaySourceEnum {

    /** 法定生成：由系统依据权威年度放假安排生成 */
    LEGAL(1, "法定生成"),
    /** 手动新建：管理员手工维护 */
    MANUAL(2, "手动新建");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttHolidaySourceEnum fromValue(Integer code) {
        for (HrAttHolidaySourceEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
