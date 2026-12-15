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
public enum MailSearchTypeEnum {

    RED_FLAG(0, "重要邮件"),
    UN_READ(1, "未读邮件"),
    DISPENSE(2, "分发邮件"),
    IS_ARCHIVES(3, "未建档邮件"),
    NO_ARCHIVES(4, "已建档邮件");


    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailSearchTypeEnum.values()).map(MailSearchTypeEnum::getKey).toList();

    private static final Map<Integer, MailSearchTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailSearchTypeEnum::getKey, Function.identity()));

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
    public static MailSearchTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }
}
