package com.huake.erp.mail.api.enums;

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
public enum MailMarkTypeEnum {

    //  0-已读|未读 1-已处理|未处理 2-标记重要邮件|取消标记重要邮件
    READ(0, "标记已读|未读"),
    DEAL(1, "标记已处理|未处理"),
    RED(2, "标记重要邮件|取消标记重要邮件"),
    RECYCLE(3, "回收邮件|回收站恢复邮件"),
    DEPRECATED(4, "删除到已删除"),
    DEPRECATED_AND_RECYCLE(5, "标记弃用并回收邮件");


    private static final List<Integer> STATUS_ENUM_KEY_LIST =
            Arrays.stream(MailMarkTypeEnum.values()).map(MailMarkTypeEnum::getKey).toList();

    private static final Map<Integer, MailMarkTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailMarkTypeEnum::getKey, Function.identity()));

    private final int key;
    private final String value;

    /**
     * 检查枚举合法性
     *
     * @return #{@link Boolean}
     */
    public static Boolean checkKey(Integer key) {
        return STATUS_ENUM_KEY_LIST.contains(key);
    }


    /**
     * 获得MailMarkTypeEnum
     *
     * @return #{@link MailMarkTypeEnum}
     */
    public static MailMarkTypeEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }
}
