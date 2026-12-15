package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 是否转换枚举(boolean)
 *
 * @author xiaokang
 * @since 2025-03-15
 */
@Getter
@AllArgsConstructor
public enum BooleanEnum {

    /**
     * 是
     */
    TRUE(Boolean.TRUE, "是"),
    /**
     * 否
     */
    FALSE(Boolean.FALSE, "否");

    private final Boolean value;

    private final String desc;

    private static final Map<Boolean, String> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BooleanEnum::getValue, BooleanEnum::getDesc));

    private static final Map<String, Boolean> VALUE_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(BooleanEnum::getDesc, BooleanEnum::getValue));

    /**
     * @param value 值
     * @return 名称
     */
    public static String getDescByValue(Boolean value) {
        return KEY_MAP.getOrDefault(value, StringUtils.EMPTY);
    }

    /**
     * @param desc 值
     * @return 名称
     */
    public static Boolean getValueByDesc(String desc) {
        return VALUE_MAP.get(desc);
    }

    /**
     * 判断描述是否存在
     */
    public static boolean exists(String desc) {
        return VALUE_MAP.containsKey(desc);
    }
}
