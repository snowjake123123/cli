package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Getter
@AllArgsConstructor
public enum LogostocsTrackApiCallCompanyEnum {
    KUAIDI100("kd100", "快递100");

    private final String code;
    private final String name;

    // 根据 code 查找枚举（数据库 → Java）
    public static LogostocsTrackApiCallCompanyEnum of(String code) {
        return Arrays.stream(values())
                .filter(e -> e.code.equalsIgnoreCase(code))
                .findFirst()
                .orElse(null);
    }
}
