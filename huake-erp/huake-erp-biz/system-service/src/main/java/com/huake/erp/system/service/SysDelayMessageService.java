package com.huake.erp.system.service;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.util.RocketMQDelayMessageUtil;
import com.huake.erp.system.api.constants.SystemConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.fory.util.StringUtils;
import org.apache.rocketmq.client.apis.ClientConfiguration;
import org.apache.rocketmq.client.apis.ClientException;
import org.apache.rocketmq.client.apis.ClientServiceProvider;
import org.apache.rocketmq.client.apis.message.Message;
import org.apache.rocketmq.client.apis.producer.Producer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * RocketMQ延迟消息发送示例服务
 * <p>
 * 演示如何发送延迟消息的各种场景（基于开源RocketMQ）
 *
 * @author heyangyang
 * @since 2025-12-16
 */
@Slf4j
@Service
public class SysDelayMessageService {

    @Value("${rocketmq.producer.endpoints:}")
    private String endpoints;

    @Value("${rocketmq.push-consumer.namespace}")
    private String namespace;

    private Producer producer;

    private ClientServiceProvider provider;

    @PostConstruct
    public void init() {
        try {
            if (endpoints != null && !endpoints.trim().isEmpty()) {
                provider = ClientServiceProvider.loadService();
                ClientConfiguration configuration = ClientConfiguration.newBuilder()
                        .setEndpoints(endpoints)
                        .build();
                producer = provider.newProducerBuilder()
                        .setClientConfiguration(configuration)
                        .build();
                log.info("RocketMQ延迟消息Producer初始化成功");
            }
        } catch (Exception e) {
            log.warn("RocketMQ延迟消息Producer初始化失败: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void destroy() {
        if (producer != null) {
            try {
                producer.close();
                log.info("RocketMQ延迟消息Producer已关闭");
            } catch (Exception e) {
                log.error("关闭RocketMQ延迟消息Producer失败", e);
            }
        }
    }

    /**
     * @param tag         tag信息
     * @param messageBody 消息内容
     * @param delayDate   延迟时间
     */
    public void sendDelayMessageByMessage(String tag, Object messageBody, Date delayDate) {
        if (ObjectUtil.hasNull(messageBody) || StringUtils.isBlank(tag)) {
            log.warn("参数有空值 tag:{}, messageBody:{}, delayDate:{}", tag, messageBody, delayDate);
            return;
        }
        int delayLevel = RocketMQDelayMessageUtil.getDelayLevelByDate(delayDate);
        String data = JSON.toJSONString(messageBody);
        log.info("发送延迟{}的消息，自动选择延迟等级: {}, 延迟时间：{}, data: {}", delayDate, delayLevel, RocketMQDelayMessageUtil.getDelayLevelDescription(delayLevel), data);
        sendMessageWithDelayLevel(SystemConstants.SYSTEM_DELAY_TOPIC, namespace + tag, data, delayLevel);
    }

    /**
     * 核心方法：发送带延迟等级的消息（开源版RocketMQ）
     *
     * @param topic       消息主题
     * @param tag         消息标签
     * @param messageBody 消息体
     * @param delayLevel  延迟等级 (1-18)
     */
    private void sendMessageWithDelayLevel(String topic, String tag, String messageBody, int delayLevel) {
        if (producer == null) {
            log.warn("RocketMQ Producer未初始化，无法发送延迟消息");
            return;
        }

        try {
            // 构建消息
            Message message = provider.newMessageBuilder()
                    .setTopic(topic)
                    .setTag(tag)
                    .setBody(messageBody.getBytes(StandardCharsets.UTF_8))
                    // 设置延迟等级（开源版RocketMQ的核心配置）
                    .setDeliveryTimestamp(System.currentTimeMillis() + getDelayMillis(delayLevel))
                    .build();

            // 发送消息
            producer.send(message);

            log.info("延迟消息发送成功 - Topic: {}, Tag: {}, DelayLevel: {}, 延迟时间: {}",
                    topic, tag, delayLevel, RocketMQDelayMessageUtil.getDelayLevelDescription(delayLevel));
        } catch (ClientException e) {
            log.error("发送延迟消息失败 - Topic: {}, Tag: {}", topic, tag, e);
        }
    }

    /**
     * 根据延迟等级获取延迟毫秒数
     */
    private long getDelayMillis(int delayLevel) {
        long[] delayTimeMillis = {
                1000L, 5000L, 10000L, 30000L, 60000L, 120000L, 180000L, 240000L, 300000L,
                360000L, 420000L, 480000L, 540000L, 600000L, 1200000L, 1800000L, 3600000L, 7200000L
        };

        if (delayLevel < 1 || delayLevel > 18) {
            throw new IllegalArgumentException("延迟等级必须在1-18之间");
        }

        return delayTimeMillis[delayLevel - 1];
    }
}
