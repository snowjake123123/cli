package com.huake.erp.message.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 消息类型
 *
 * @author xiaokang
 * @since 2023-07-26
 */
@Getter
@AllArgsConstructor
public enum MessageTypeEnum {

    SYS_NOTICE(1, "系统通知"),

    TASK(2, "任务消息"),

    BUSINESS(3, "业务消息"),

    WARNING(4, "预警消息"),

    APPROVE(5, "审批消息");

    private final int key;

    private final String value;


    public static final Map<Integer, MessageTypeEnum> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(MessageTypeEnum::getKey, Function.identity()));

    /**
     * 获取枚举value
     *
     * @param msgKey 消息key
     * @return msgTitle
     */
    public static String parseMsgTypeStr(Integer msgKey) {
        if (KEY_MAP.containsKey(msgKey)) {
            return KEY_MAP.get(msgKey).getValue();
        }
        return null;
    }

}
