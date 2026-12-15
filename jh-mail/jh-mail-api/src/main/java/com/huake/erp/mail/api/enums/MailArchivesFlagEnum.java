package com.huake.erp.mail.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 建档标志 1-已建档且包含当前分管人 2-已建档但不包含当前分管人 3-已建档公海客户 4-未建档 5-疑似建档 6-限制建档
 *
 * @author xiaokang
 * @since 2024-04-29
 */
@Getter
@AllArgsConstructor
public enum MailArchivesFlagEnum {

    ARCHIVES_WITH_OWNER(1, "已建档且包含当前分管人"),
    ARCHIVES_NO_OWNER(2, "已建档但不包含当前分管人"),
    ARCHIVES_PUBLIC(3, "已建档公海客户"),
    NO_ARCHIVES(4, "未建档"),
    UNCERTAIN_ARCHIVES(5, "疑似建档"),
    LIMIT_ARCHIVES(6, "限制建档");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailArchivesFlagEnum.values()).map(MailArchivesFlagEnum::getKey).toList();

    private static final Map<Integer, MailArchivesFlagEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailArchivesFlagEnum::getKey, Function.identity()));

    private final Integer key;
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
    public static MailArchivesFlagEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

}
