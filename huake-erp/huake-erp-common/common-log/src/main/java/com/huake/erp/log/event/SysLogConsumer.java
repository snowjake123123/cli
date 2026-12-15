package com.huake.erp.log.event;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.log.support.SysLogService;
import com.huake.erp.model.system.entity.SysLog;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * 操作日志消费者
 *
 * @author xiaokang
 * @since 2025-12-22
 */
@Slf4j
@Service
@RocketMQMessageListener(topic = SysLogTopicGroup.SYS_LOG_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}",
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + SysLogTopicGroup.SYS_LOG_CONSUMER_GROUP)
public class SysLogConsumer implements RocketMQListener {


    @Resource
    private SysLogService logService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            ByteBuffer body = messageView.getBody();
            String messageBodyStr = StandardCharsets.UTF_8.decode(body).toString();
            SysLog sysLog = JSON.parseObject(messageBodyStr, SysLog.class);
            logService.saveLog(sysLog);
//            log.info("【MQ-消费成功】系统操作日志事件消息成功 参数：{}", sysLog);
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("【MQ-消费失败】系统操作日志事件消息失败 参数：{}", messageView, e);
            if (messageView.getDeliveryAttempt() > 3) {
                log.error("【MQ-消费失败】系统操作日志事件消息失败次数大于3次，忽略消费，messageId={}",
                        messageView.getMessageId());
                return ConsumeResult.SUCCESS;
            }
            return ConsumeResult.FAILURE;
        }
    }
}
