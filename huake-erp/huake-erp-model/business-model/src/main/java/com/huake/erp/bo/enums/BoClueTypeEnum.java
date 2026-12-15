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
public enum BoClueTypeEnum {
    ALL_CLUE(0, "私海+公海"),

    PRIVATE_CLUE(1, "私海"),

    OPEN_CLUE(2, "公海");

    private final Integer code;

    private final String desc;

    BoClueTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final Map<Integer, BoClueTypeEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoClueTypeEnum::getCode, Function.identity()));

    public static BoClueTypeEnum getClueTypeByCode(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }
}
