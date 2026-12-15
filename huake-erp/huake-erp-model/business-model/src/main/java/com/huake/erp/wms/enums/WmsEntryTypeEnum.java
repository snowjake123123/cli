package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 入库单业务类想
 *
 * @author kimi
 * @since 2023-04-04
 **/
@Getter
@AllArgsConstructor
public enum WmsEntryTypeEnum {
    NONE(0, "默认", "WmsEntryTypeEnum.NONE"),
    NORM(1, "标准入库", "WmsEntryTypeEnum.NORM"),
    GIFT(2, "赠品入库", "WmsEntryTypeEnum.GIFT"),
    INFERIOR(3, "次品入库", "WmsEntryTypeEnum.INFERIOR");
    private final Integer entryType;
    private final String entryTypeName;
    private final String i18nKey;
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(WmsEntryTypeEnum.values()).map(WmsEntryTypeEnum::getEntryType).toList();
    private static final Map<Integer, WmsEntryTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WmsEntryTypeEnum::getEntryType,
                    Function.identity()));

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        if (!checkValue(type)) {
            return null;
        }
        return KEY_MAP.get(type).getEntryTypeName();
    }

    /**
     * @param type 类型
     * @return 值
     */
    public static String getI18nKeyByType(Integer type) {
        if (!checkValue(type)) {
            return null;
        }
        return KEY_MAP.get(type).getI18nKey();
    }

    /**
     * @param type 类型
     * @return 枚举
     */
    public static WmsEntryTypeEnum getEnumByType(Integer type) {
        return KEY_MAP.get(type);
    }
}
