package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出库单业务类想
 *
 * @author kimi
 * @since 2023-04-04
 **/
@Getter
@AllArgsConstructor
public enum WmsOutboundTypeEnum {
    NONE(0, "默认"),
    NORM(1, "标准出库"),
    GIFT(2, "赠品出库"),
    INFERIOR(3, "次品出库");
    private final Integer type;
    private final String name;
    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(WmsOutboundTypeEnum.values()).map(WmsOutboundTypeEnum::getType).toList();
    private static final Map<Integer, WmsOutboundTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WmsOutboundTypeEnum::getType,
                    Function.identity()));

    public static WmsOutboundTypeEnum getByType(Integer type) {
        return KEY_MAP.get(type);
    }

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
        return KEY_MAP.get(type).getName();
    }
}
