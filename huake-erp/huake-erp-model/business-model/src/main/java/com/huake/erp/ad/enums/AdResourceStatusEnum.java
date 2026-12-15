package com.huake.erp.ad.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 广告台账资源执行状态枚举（PRD 4.2.2：未开始/执行中/已完成）
 *
 * @author 苗朝府
 * @since 2026-07-30
 */
@Getter
@AllArgsConstructor
public enum AdResourceStatusEnum {

    NOT_STARTED(0, "未开始"),
    EXECUTING(1, "执行中"),
    COMPLETED(2, "已完成");

    private final Integer code;
    private final String desc;

    public static String getDescByCode(Integer code) {
        if (code == null) {
            return "";
        }
        for (AdResourceStatusEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getDesc();
            }
        }
        return "";
    }
}
