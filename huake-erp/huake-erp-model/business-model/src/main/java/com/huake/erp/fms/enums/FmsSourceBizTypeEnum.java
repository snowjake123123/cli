package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票存根-来源业务类型枚举
 *
 * @author kimi
 * @since 2026-06-11
 **/
@Getter
public enum FmsSourceBizTypeEnum {

    MANUAL(1, "手工"),
    IMPORT(2, "导入"),
    TRAVEL_EXPENSE(3, "差旅报销单"),
    INPUT_INVOICE(4, "进项发票"),
    OUTPUT_INVOICE(5, "销项发票");

    private static final Map<Integer, FmsSourceBizTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsSourceBizTypeEnum::getType, Function.identity()));
    private final Integer type;
    private final String name;

    FmsSourceBizTypeEnum(Integer type, String name) {
        this.type = type;
        this.name = name;
    }

    /**
     * @param type 值
     * @return 名称
     */
    public static String getNameByType(Integer type) {
        FmsSourceBizTypeEnum e = KEY_MAP.get(type);
        return e == null ? null : e.getName();
    }
}
