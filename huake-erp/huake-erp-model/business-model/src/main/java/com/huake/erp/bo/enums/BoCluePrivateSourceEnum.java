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
public enum BoCluePrivateSourceEnum {
    CREATE(0, "创建"),

    ALLOT(1, "分配"),

    RECEIVE(2, "领取");

    private Integer code;

    private String desc;

    BoCluePrivateSourceEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }


    private static final Map<Integer, BoCluePrivateSourceEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoCluePrivateSourceEnum::getCode, Function.identity()));


    public static BoCluePrivateSourceEnum getCluePrivateSourceByCode(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }
}
