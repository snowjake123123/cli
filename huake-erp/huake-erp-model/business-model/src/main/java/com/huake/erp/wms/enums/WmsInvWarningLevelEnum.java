package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预警级别：1-普通，2-警告，3-紧急枚举
 *
 * @author lwk
 * @since 2026-01-19
 */
@Getter
@AllArgsConstructor
public enum WmsInvWarningLevelEnum {

    NORMAL(1, "普通"),
    WARNING(2, "警告"),
    URGENT(3, "紧急");

    private final Integer value;
    private final String desc;

    public static WmsInvWarningLevelEnum getByValue(Integer value) {
        for (WmsInvWarningLevelEnum type : values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 获取预警级别描述
     */
    public static String getWarningLevelDesc(Integer level) {
        WmsInvWarningLevelEnum levelEnum = WmsInvWarningLevelEnum.getByValue(level);
        return levelEnum != null ? levelEnum.getDesc() : "";
    }
}
