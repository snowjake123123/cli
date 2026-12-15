package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件收件人类型枚举
 *
 * @author xiaokang
 * @since 2024-04-30
 */
@Getter
@AllArgsConstructor
public enum MailAddressEnum {

    REPLY(0, "回复地址"),
    TO(1, "收件人"),
    CC(2, "抄送人"),
    BCC(3, "密送人"),
    FROM(4, "发件人");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailAddressEnum.values())
                    .map(MailAddressEnum::getKey).toList();

    private static final Map<Integer, MailAddressEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailAddressEnum::getKey, Function.identity()));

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
     * 获得Enum
     *
     * @return #{@link MailSendStatusEnum}
     */
    public static MailAddressEnum parseByKey(Integer key) {
        return KEY_MAP.get(key);
    }


}
