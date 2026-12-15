package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-02-23
 */
@Getter
@AllArgsConstructor
public enum MailPriorityLevelEnum {

    HIGH("1", "紧急"),
    COMMON("3", "普通"),
    LOW("5", "低");

    private static final List<String> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailPriorityLevelEnum.values())
                    .map(MailPriorityLevelEnum::getKey).toList();

    private static final Map<String, MailPriorityLevelEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailPriorityLevelEnum::getKey, Function.identity()));
    private static final Map<String, MailPriorityLevelEnum> VALUE_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailPriorityLevelEnum::getValue, Function.identity()));

    private final String key;
    private final String value;


    /**
     * 检查枚举合法性
     *
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(String value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


    /**
     * 获得MailMarkTypeEnum
     *
     * @return #{@link MailMarkTypeEnum}
     */
    public static MailPriorityLevelEnum parseByKey(String key) {
        if (KEY_MAP.containsKey(key)) {
            return KEY_MAP.get(key);
        }
        return COMMON;
    }

    /**
     * 获得MailMarkTypeEnum
     *
     * @return #{@link MailMarkTypeEnum}
     */
    public static MailPriorityLevelEnum parseByValue(String value) {
        return VALUE_MAP.get(value);
    }

}
