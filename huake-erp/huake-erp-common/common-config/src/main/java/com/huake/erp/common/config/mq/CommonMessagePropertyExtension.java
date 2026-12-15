package com.huake.erp.common.config.mq;

import com.huake.erp.common.mq.processor.MessagePropertyExtension;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 通用消息属性扩展实现
 * 为RocketMQ消息自动添加用户上下文信息（token等）
 * <p>
 * 使用条件：
 * 1. 项目中存在MessagePropertyExtension接口（即引入了MQ相关依赖）
 * 2. 配置erp.mq.token.extension.enabled=true（默认开启）
 *
 * @author 杨海生
 * @since 2025-7-31
 */
@Slf4j
@Component
@ConditionalOnClass(MessagePropertyExtension.class)
@ConditionalOnProperty(name = "erp.mq.token.extension.enabled", havingValue = "true", matchIfMissing = true)
public class CommonMessagePropertyExtension implements MessagePropertyExtension {

    @Override
    public Map<String, String> addExtensionProperties(Long id, String topic, String tags,
                                                      String messageBody, String businessKey,
                                                      Map<String, String> systemProperties) {
        Map<String, String> properties = new HashMap<>();

        try {
            // 获取用户上下文属性并添加到消息中
            Map<String, String> userContextProperties = MqTokenExtension.getUserContextProperties();
            if (!userContextProperties.isEmpty()) {
                properties.putAll(userContextProperties);
                log.debug("为消息添加用户上下文属性: {}", userContextProperties.keySet());
            }
        } catch (Exception e) {
            log.warn("添加消息属性扩展时发生异常", e);
            // 不抛出异常，确保消息发送不会因为扩展属性失败而中断
        }

        return properties;
    }

    @Override
    public int getOrder() {
        return 100;
    }
}