package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author jiangzc
 * @since 2025-06-30
 */

@Getter
@AllArgsConstructor
public enum ChangeTypeEnum {

    INCREMENT(0, "增量"),
    DELETERIOUS(1, "减量"),
    CONSUME(2, "消耗"),
    FREEZE(3, "冻结"),
    RELEASE(4, "释放"),
    SETTLE_EXTRA(5, "补扣");

    private final int value;
    private final String description;

    public static ChangeTypeEnum fromValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (ChangeTypeEnum type : values()) {
            if (type.getValue() == value) {
                return type;
            }
        }
        return null;
    }

    public static String get(Integer logType) {
        for (ChangeTypeEnum type : values()) {
            if (logType == type.getValue()) {
                return type.getDescription();
            }
        }
        return null;
    }
}
