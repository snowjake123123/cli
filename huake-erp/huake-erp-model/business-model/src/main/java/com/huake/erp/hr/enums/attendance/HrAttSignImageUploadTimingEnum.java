package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作签到图片上传时间枚举。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttSignImageUploadTimingEnum {

    /** 仅签到上传上传 */
    SIGN_IN_ONLY(1, "仅签到上传"),
    /** 仅签退上传 */
    SIGN_OUT_ONLY(2, "仅签退上传"),
    /** 签到签退都上传 */
    SIGN_IN_AND_OUT(3, "签到签退都上传");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttSignImageUploadTimingEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttSignImageUploadTimingEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}