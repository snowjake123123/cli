package com.huake.erp.bo.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 线索规则类型枚举
 *
 * @author lwk
 * @date 2025/03/06
 */
@Getter
public enum BoReleaseTypeEnum {

    MANUAL(1, "用户手动释放"),

    AUTO(2, "系统自动释放");

    private Integer code;

    private String desc;

    BoReleaseTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }


    private static final Map<Integer, BoReleaseTypeEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoReleaseTypeEnum::getCode, Function.identity()));


    public static BoReleaseTypeEnum getReleaseTypeByCode(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }
}
