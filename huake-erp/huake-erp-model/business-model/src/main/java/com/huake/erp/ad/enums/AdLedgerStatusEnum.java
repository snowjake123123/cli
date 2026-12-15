package com.huake.erp.ad.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 广告台账执行状态枚举
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@AllArgsConstructor
public enum AdLedgerStatusEnum {

    PENDING(0, "待执行"),
    EXECUTING(1, "执行中"),
    PAUSED(2, "暂停待调整"),
    FINISHED(3, "已结束");

    private final Integer code;
    private final String desc;

    public static String getDescByCode(Integer code) {
        if (code == null) {
            return "";
        }
        for (AdLedgerStatusEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getDesc();
            }
        }
        return "";
    }
}
