package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * @author jiangzc
 * @since 2026-04-29
 */

@Getter
public enum HrEmployeeIdCardTypeEnum {

    /**
     * 居民身份证
     */
    ID_CARD(1, "居民身份证"),
    /**
     * 港澳台通行证
     */
    HK_MACAO_TAIWAN_PASS(2, "港澳台通行证"),
    /**
     * 外国人永久居留证
     */
    FOREIGNER_PERMANENT_RESIDENCE(3, "外国人永久居留证"),
    /**
     * 军官证/士兵证
     */
    MILITARY_OFFICER_CARD(4, "军官证/士兵证"),
    /**
     * 驾驶证
     */
    DRIVER_LICENSE(5, "驾驶证"),
    /**
     * 其他
     */
    OTHER(6, "其他");

    private final Integer code;
    private final String desc;

    HrEmployeeIdCardTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    // ====================== 工具方法 ======================

    /**
     * 根据code获取枚举，不存在返回null
     */
    public static HrEmployeeIdCardTypeEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrEmployeeIdCardTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 根据中文描述获取枚举，Excel导入专用，不存在返回null
     */
    public static HrEmployeeIdCardTypeEnum getByDesc(String desc) {
        if (desc == null || desc.isBlank()) {
            return null;
        }
        for (HrEmployeeIdCardTypeEnum type : values()) {
            if (type.getDesc().equals(desc.trim())) {
                return type;
            }
        }
        return null;
    }

    /**
     * 根据code获取描述
     */
    public static String getDescByCode(Integer code) {
        HrEmployeeIdCardTypeEnum type = getByCode(code);
        return type == null ? "" : type.getDesc();
    }
}

