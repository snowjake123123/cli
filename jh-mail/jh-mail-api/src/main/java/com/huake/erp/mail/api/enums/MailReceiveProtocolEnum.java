package com.huake.erp.mail.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮箱接收协议
 *
 * @author xiaokang
 * @since 2023-09-04
 */
@Getter
@AllArgsConstructor
public enum MailReceiveProtocolEnum {

    POP3("pop3s", "邮局协议版本3", 110),

    IMAP("imap", "全称Simple Mail Transfer Protocol，简单邮件传输协议", 25),

    IMAPS("imaps", "全称Simple Mail Transfer Protocol，简单邮件传输协议", 25),

    EXCHANGE("mime", "全称Simple Mail Transfer Protocol，简单邮件传输协议", 25);

    private final String key;

    private final String description;

    private final int port;


    private static final List<String> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailReceiveProtocolEnum.values()).map(MailReceiveProtocolEnum::getKey).toList();

    private static final Map<String, MailReceiveProtocolEnum> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(MailReceiveProtocolEnum::getKey, Function.identity()));


    /**
     * 获取枚举值
     *
     * @return true or false
     */
    public static MailReceiveProtocolEnum getEnumByKey(String key) {
        if (KEY_MAP.containsKey(key)) {
            return KEY_MAP.get(key);
        }
        return null;
    }


}
