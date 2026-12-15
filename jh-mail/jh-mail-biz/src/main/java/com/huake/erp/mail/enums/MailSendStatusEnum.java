package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件发送状态
 *
 * @author xiaokang
 * @since 2023-10-09
 */
@Getter
@AllArgsConstructor
public enum MailSendStatusEnum {

    UN_SEND(-1, "未发送"),
    SUCCESS(0, "发送成功"),
    FAILED(1, "发送失败"),
    SENDING(2, "发送中");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(MailSendStatusEnum.values())
                    .map(MailSendStatusEnum::getKey).toList();

    private static final Map<Integer, MailSendStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailSendStatusEnum::getKey, Function.identity()));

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
    public static MailSendStatusEnum parseByKey(Integer key) {
        return KEY_MAP.get(key);
    }


}
