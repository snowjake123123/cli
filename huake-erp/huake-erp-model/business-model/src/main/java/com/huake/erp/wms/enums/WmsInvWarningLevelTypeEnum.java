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
public enum WmsInvWarningLevelTypeEnum {

    NORMAL_OVER_STOCK(1, 1, true, "普通超量库存"),
    NORMAL_LOW_STOCK(2, 1, false, "普通不足库存"),
    WARNING_OVER_STOCK(3, 2, true, "警告超量库存"),
    WARNING_LOW_STOCK(4, 2, false, "警告不足库存"),
    URGENT_OVER_STOCK(5, 3, true, "紧急超量库存"),
    URGENT_LOW_STOCK(6, 3, false, "紧急不足库存");

    private final Integer value;
    private final Integer level;
    private final Boolean isOver;
    private final String desc;

    /**
     * 获取预警级别描述
     */
    public static WmsInvWarningLevelTypeEnum getWarningLevelTypeByLevel(Integer level, Boolean isOver) {
        for (WmsInvWarningLevelTypeEnum type : values()) {
            if (type.getLevel().equals(level) && type.getIsOver().equals(isOver)) {
                return type;
            }
        }
        return null;
    }

    public static WmsInvWarningLevelTypeEnum getWarningLevelTypeByValue(Integer value) {
        for (WmsInvWarningLevelTypeEnum type : values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }
        return null;
    }
}
