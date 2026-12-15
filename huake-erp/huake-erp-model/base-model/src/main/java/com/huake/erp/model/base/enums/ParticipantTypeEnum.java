package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 计划状态枚举
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@Getter
@AllArgsConstructor
public enum ParticipantTypeEnum {
    JOIN(0, "参与人"),
    REMIND(1, "抄送人"),
    MAIN(2, "负责人"),
    ALL(3, "全部");

    private final Integer value;

    private final String name;
    /**
     * 获取值集合
     */
    private static final List<Integer> PARTICIPANT_VALUE_LIST =
            Arrays.stream(ParticipantTypeEnum.values()).map(ParticipantTypeEnum::getValue).toList();

    private static final Map<Integer, ParticipantTypeEnum> PARTICIPANT_KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(ParticipantTypeEnum::getValue, Function.identity()));

    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PARTICIPANT_VALUE_LIST.contains(value);
    }

    /**
     * 获取枚举
     *
     * @param value 值
     * @return 枚举
     */
    public static ParticipantTypeEnum getByValue(Integer value) {
        return PARTICIPANT_KEY_MAP.get(value);
    }
}
