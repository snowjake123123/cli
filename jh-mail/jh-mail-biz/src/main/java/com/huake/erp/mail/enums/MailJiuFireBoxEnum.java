package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 久火邮箱文件夹枚举
 *
 * @author xiaokang
 * @since 2025-03-31
 */
@Getter
@AllArgsConstructor
public enum MailJiuFireBoxEnum {

    UN_DEAL_INBOX(1, "待处理"),
    RECEIVE_INBOX(2, "收件箱"),
    IMPORTANT_INBOX(3, "重要邮件"),
    CLUE_INBOX(4, "线索邮件"),
    JUNK_INBOX(5, "垃圾邮件"),
    DISPENSE_INBOX(6, "分发邮件");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailJiuFireBoxEnum.values()).map(MailJiuFireBoxEnum::getKey).toList();

    private static final Map<Integer, MailJiuFireBoxEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailJiuFireBoxEnum::getKey, Function.identity()));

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
    public static MailJiuFireBoxEnum parseValue(Integer key) {
        return KEY_MAP.get(key);
    }

}
