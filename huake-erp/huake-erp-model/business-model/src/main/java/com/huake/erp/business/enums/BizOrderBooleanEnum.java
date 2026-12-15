package com.huake.erp.business.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 是否转换枚举(boolean)
 *
 * @author heyangyang
 * @since 2023-10-08
 */
@Getter
@AllArgsConstructor
public enum BizOrderBooleanEnum {

    /**
     * 空
     */
    EMPTY(null, null, null),
    /**
     * 是
     */
    COMMERCE_AND_TRADE(true, "是", 1),
    /**
     * 否
     */
    PRODUCTION(false, "否", 0);

    private final Boolean boolVal;

    private final String desc;
    private final Integer numVal;
    /**
     * 描述集合
     */
    private static final List<String> DESC_ENUM_VALUE_LIST =
            Arrays.stream(BizOrderBooleanEnum.values()).map(BizOrderBooleanEnum::getDesc).toList();
    /**
     * 值集合
     */
    private static final List<Integer> VAL_ENUM_VALUE_LIST =
            Arrays.stream(BizOrderBooleanEnum.values()).map(BizOrderBooleanEnum::getNumVal).toList();

    private static final Map<Boolean, BizOrderBooleanEnum> BOOLEAN_KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderBooleanEnum::getBoolVal, Function.identity()));
    private static final Map<Integer, BizOrderBooleanEnum> NUM_KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderBooleanEnum::getNumVal, Function.identity()));

    private static final Map<String, BizOrderBooleanEnum> DESC_KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BizOrderBooleanEnum::getDesc, Function.identity()));

    /**
     * 校验枚举合法性
     *
     * @param desc desc
     * @return value 是否存在
     */
    public static Boolean checkDesc(String desc) {
        if (CharSequenceUtil.isBlank(desc)) {
            return false;
        }
        return DESC_ENUM_VALUE_LIST.contains(desc);
    }

    /**
     * 校验枚举合法性
     *
     * @param val val
     * @return value 是否存在
     */
    public static Boolean checkVal(Integer val) {
        if (Objects.isNull(val)) {
            return false;
        }
        return VAL_ENUM_VALUE_LIST.contains(val);
    }

    /**
     * @param val 值
     * @return 名称
     */
    public static String getDescByNumVal(Integer val) {
        if (Boolean.FALSE.equals(checkVal(val))) {
            return null;
        }
        return NUM_KEY_MAP.getOrDefault(val, null).getDesc();
    }

    /**
     * @param bool 值
     * @return 名称
     */
    public static String getDescByBoolVal(Boolean bool) {
        if (Objects.isNull(bool)) {
            return null;
        }
        return BOOLEAN_KEY_MAP.getOrDefault(bool, null).getDesc();
    }

    /**
     * @param desc 值
     * @return 名称
     */
    public static Boolean getBoolByDesc(String desc) {
        if (Boolean.FALSE.equals(checkDesc(desc))) {
            return null;
        }
        return DESC_KEY_MAP.getOrDefault(desc, null).getBoolVal();
    }
}


