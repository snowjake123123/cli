package com.huake.erp.bo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @description: 线索阶段 enum
 * @date 2025/03/06
 */
@Getter
@AllArgsConstructor
public enum BoClueStageEnum {

    STAGE_TYPE_ONE(1, "初步接洽"),

    STAGE_TYPE_TWO(2, "需求确认"),

    STAGE_TYPE_THREE(3, "报价方案"),

    STAGE_TYPE_FOUR(4, "商务谈判"),

    STAGE_TYPE_FIVE(5, "签订合同"),

    STAGE_TYPE_SIX(6, "无效线索");

    private final Integer code;

    private final String desc;


    /**
     * code枚举map
     */
    private static final Map<Integer, BoClueStageEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoClueStageEnum::getCode, Function.identity()));

    /**
     * name枚举map
     */
    private static final Map<String, BoClueStageEnum> VALUE_NAME_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BoClueStageEnum::getDesc, Function.identity()));

    /**
     * 获取code定义enum
     *
     * @param code
     */
    public static BoClueStageEnum getStageEnum(Integer code) {
        return VALUE_MAP.getOrDefault(code, null);
    }

    /**
     * 获取name定义enum
     *
     * @param desc
     */
    public static BoClueStageEnum getStageEnum(String desc) {
        return VALUE_NAME_MAP.getOrDefault(desc, null);
    }
}
