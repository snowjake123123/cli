package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * APP 当前打卡页面状态。
 *
 * @author lwk
 * @since 2026-09-23
 */
@Getter
@AllArgsConstructor
public enum HrAttPunchPageStatusEnum {

    NORMAL(1, "正常"),
    NO_GROUP(2, "未加入考勤组"),
    SCOPE_PENDING(3, "归属待确认"),
    NO_PUNCH(4, "无需打卡"),
    NO_METHOD(5, "未配置打卡方式");

    /**
     * 页面状态编码。
     */
    private final Integer code;

    /**
     * 页面状态名称。
     */
    private final String name;

    /**
     * 按编码获取枚举，未命中返回 null。
     *
     * @param code 页面状态编码
     * @return 页面状态枚举或 null
     */
    public static HrAttPunchPageStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttPunchPageStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
