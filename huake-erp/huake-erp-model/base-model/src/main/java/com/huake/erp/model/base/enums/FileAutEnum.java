package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 任务基础枚举
 *
 * @author zhangfan
 * @since 2024-03-29
 **/
@Getter
@AllArgsConstructor
public enum FileAutEnum {
    NOTHING(0L, "无"),
    NULL(1L, "null");

    private final Long value;
    /**
     * 获取值集合
     */
    private static final List<Long> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(FileAutEnum.values()).map(FileAutEnum::getValue).toList();
    private final String plateName;


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Long value) {
        return PD_PLATE_NAMEENUM_VALUE_LIST.contains(value);
    }

}
