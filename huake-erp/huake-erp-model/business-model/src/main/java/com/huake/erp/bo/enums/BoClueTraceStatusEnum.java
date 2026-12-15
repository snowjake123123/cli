package com.huake.erp.bo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @description: 跟进状态 enum
 * @date 2025/03/06
 */
@Getter
@AllArgsConstructor
public enum BoClueTraceStatusEnum {

    TRACE_STATUS_ONE(1, "未跟进"),

    TRACE_STATUS_TWO(2, "跟进中"),

    TRACE_STATUS_THREE(3, "已关闭");

    private final Integer code;

    private final String desc;


    /**
     * code枚举map
     */
    private static final Map<Integer, BoClueTraceStatusEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoClueTraceStatusEnum::getCode, Function.identity()));

    /**
     * name枚举map
     */
    private static final Map<String, BoClueTraceStatusEnum> VALUE_NAME_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoClueTraceStatusEnum::getDesc, Function.identity()));

    /**
     * 获取定义code体enum
     *
     * @param code 消息体code
     */
    public static BoClueTraceStatusEnum getTraceStatusEnum(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }

    /**
     * 获取name定义enum
     *
     * @param desc
     */
    public static BoClueTraceStatusEnum getTraceStatusEnum(String desc) {
        return VALUE_NAME_MAP.getOrDefault(desc, null);
    }
}
