package com.huake.erp.mail.config;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.mail.constants.MailConsumerGroupConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.support.DefaultListenerContainer;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * rocketmq消费者属性配置类
 *
 * @author 杨海生
 * @since 2025-11-29
 */
@Slf4j
@Component
public class RocketMQDynamicConfigProcessor implements BeanPostProcessor, EnvironmentAware {

    // 配置映射表：Key = 消费者组标识(常量), Value = 配置文件前缀
    private static final Map<String, String> CONFIG_MAPPING = new HashMap<>();

    // 1. 在这里统一管理配置映射，新增消费者组只需加一行代码
    static {
        // 邮件账号任务 -> rocketmq.mail.account
        CONFIG_MAPPING.put(MailConsumerGroupConstants.MAIL_ACCOUNT_TASK_CONSUMER_GROUP, "rocketmq.mail.account");
        // 邮件UID批处理任务 -> rocketmq.mail.parse
        CONFIG_MAPPING.put(MailConsumerGroupConstants.MAIL_BATCH_UID_TASK_CONSUMER_GROUP, "rocketmq.mail.parse");
    }

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        // 只拦截 RocketMQ 容器
        if (bean instanceof DefaultListenerContainer) {
            DefaultListenerContainer container = (DefaultListenerContainer) bean;
            String actualGroupName = container.getConsumerGroup();

            // 2. 遍历映射表，寻找匹配的配置
            for (Map.Entry<String, String> entry : CONFIG_MAPPING.entrySet()) {
                String groupKey = entry.getKey();
                String propertyPrefix = entry.getValue();

                // 匹配成功
                if (StrUtil.contains(actualGroupName, groupKey)) {
                    applyConfig(container, actualGroupName, propertyPrefix);
                    // 找到匹配项后通常可以 break，避免重复匹配（取决于你的业务逻辑）
                    break;
                }
            }
        }
        return bean;
    }

    /**
     * 3. 提取公共方法，统一处理属性读取和赋值逻辑
     */
    private void applyConfig(DefaultListenerContainer container, String groupName, String prefix) {
        // 拼接配置 Key
        String threadKey = prefix + ".thread-count";
        String cacheKey = prefix + ".max-cache";

        // 读取配置
        Integer threadCount = environment.getProperty(threadKey, Integer.class);
        Integer maxCache = environment.getProperty(cacheKey, Integer.class);

        // 动态设置并打印日志
        if (threadCount != null) {
            int oldVal = container.getConsumptionThreadCount(); // 获取旧值对比
            container.setConsumptionThreadCount(threadCount);
            log.info(">>> [RocketMQ动态配置] 消费者组 [{}] 线程数已调整: {} -> {}", groupName, oldVal, threadCount);
        }

        if (maxCache != null) {
            // 注意：RocketMQ 容器可能没有直接的 getter 获取 maxCachedMessageCount，日志里直接打印新值即可
            container.setMaxCachedMessageCount(maxCache);
            log.info(">>> [RocketMQ动态配置] 消费者组 [{}] 最大缓存数已调整为: {}", groupName, maxCache);
        }
    }
}
