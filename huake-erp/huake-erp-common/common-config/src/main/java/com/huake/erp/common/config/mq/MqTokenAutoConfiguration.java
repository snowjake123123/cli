package com.huake.erp.common.config.mq;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MQ Token传递自动配置类
 * 当项目中存在MQ相关依赖时，自动注册token传递功能
 *
 * @author 杨海生
 * @since 2025-7-31
 */
@Slf4j
@Configuration
@ConditionalOnClass(name = {"com.huake.erp.common.mq.processor.MessagePropertyExtension", "org.apache.rocketmq.client.core.RocketMQClientTemplate"})
@ConditionalOnProperty(name = "erp.mq.token.extension.enabled", havingValue = "true", matchIfMissing = true)
public class MqTokenAutoConfiguration {

    @Bean
    public CommonMessagePropertyExtension commonMessagePropertyExtension() {
        log.info("启用MQ消息Token传递功能");
        return new CommonMessagePropertyExtension();
    }
}
