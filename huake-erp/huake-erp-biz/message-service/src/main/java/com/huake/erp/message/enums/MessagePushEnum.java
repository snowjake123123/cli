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
public enum MessagePushEnum {

    // 0-其他消息 1-聊天消息(前端显式N秒后会自动关闭) 2- 作废待办消息 3-权限被刷新消息弹窗

    OTHER_PUSH(0, "其他消息"),

    CHAT_PUSH(1, "聊天消息"),

    RELOAD_PUSH(2, "重载刷新消息"),

    AUTH_PUSH(3, "权限被刷新消息弹窗");

    private final int key;

    private final String value;


    public static final Map<Integer, MessagePushEnum> KEY_MAP = Arrays.stream(values())
            .collect(Collectors.toMap(MessagePushEnum::getKey, Function.identity()));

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
