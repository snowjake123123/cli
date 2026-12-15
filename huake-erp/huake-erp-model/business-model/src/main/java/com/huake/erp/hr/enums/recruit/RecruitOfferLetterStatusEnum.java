package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 录取通知的状态枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-28
 */
@Getter
@AllArgsConstructor
public enum RecruitOfferLetterStatusEnum {

    UNSENT(0, "未发送"),
    SENT(1, "已发送");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

    private static final Map<Integer, RecruitOfferLetterStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(RecruitOfferLetterStatusEnum::getValue, Function.identity()));
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(RecruitOfferLetterStatusEnum.values()).map(RecruitOfferLetterStatusEnum::getValue).toList();

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Integer value) {
        if (Boolean.FALSE.equals(checkValue(value))) {
            return null;
        }
        return KEY_MAP.get(value).getDesc();
    }


}
