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
 * @since 2023-02-14
 */
@Getter
@AllArgsConstructor
public enum MailTemplateTypeEnum {

    //  0-公司 1-个人
    PUBLIC(0, "公司"),
    PERSON(1, "个人");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailTemplateTypeEnum.values()).map(MailTemplateTypeEnum::getKey).toList();

    private static final Map<Integer, MailTemplateTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailTemplateTypeEnum::getKey, Function.identity()));

    private final int key;
    private final String value;


    /**
     * 检查枚举合法性
     *
     * @return #{@link Boolean}
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }


    /**
     * 获得MailMarkTypeEnum
     *
     * @return #{@link MailMarkTypeEnum}
     */
    public static MailTemplateTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

}
