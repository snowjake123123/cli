package com.huake.erp.mail.util;

import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.apis.message.MessageView;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * 消息视图工具类
 */
@Slf4j
public class MessageViewUtil {

    public static <T> T getBodyObject(MessageView messageView, Class<T> clazz) {
        try {
            ByteBuffer body = messageView.getBody();
            String messageBodyStr = StandardCharsets.UTF_8.decode(body).toString();
            return JSON.parseObject(messageBodyStr, clazz);
        } catch (Exception e) {
            log.error("从 MessageView 中提取对象失败, messageId: {}",
                    messageView.getMessageId(), e);
            throw new RuntimeException("消息解析失败", e);
        }
    }
}
