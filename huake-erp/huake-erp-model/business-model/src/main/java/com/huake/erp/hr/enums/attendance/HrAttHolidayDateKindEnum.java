package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节假日日期性质枚举。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttHolidayDateKindEnum {

    /**
     * 节假日。
     */
    FESTIVAL(1, "节假日"),
    /**
     * 调休上班日。
     */
    WORKDAY(2, "调休上班日"),
    /**
     * 连休休息日。
     */
    REST(3, "休息日");

    /**
     * 日期性质编码。
     */
    private final Integer code;
    /**
     * 日期性质名称。
     */
    private final String name;

    /**
     * 转换为考勤日期类型。
     *
     * @return 1工作日、2休息日、3节假日
     */
    public int toDateType() {
        return switch (this) {
            case FESTIVAL -> 3;
            case WORKDAY -> 1;
            case REST -> 2;
        };
    }

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttHolidayDateKindEnum fromValue(Integer code) {
        for (HrAttHolidayDateKindEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
