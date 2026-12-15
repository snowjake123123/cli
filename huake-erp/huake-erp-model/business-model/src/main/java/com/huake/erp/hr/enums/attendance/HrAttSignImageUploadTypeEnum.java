package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作签到图片上传方式枚举。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttSignImageUploadTypeEnum {

    /** 仅现场拍照 */
    CAMERA_ONLY(1, "只能拍照"),
    /** 拍照或相册上传 */
    CAMERA_OR_ALBUM(2, "拍照、相册上传");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttSignImageUploadTypeEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttSignImageUploadTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}