package com.huake.erp.system.consumer;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.log.event.FieldChangeLogTopicGroup;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.system.service.SysFieldChangeLogService;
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
 * 字段变更日志消费者
 * 负责消费字段变更日志消息，并保存到数据库
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
@Service
@RocketMQMessageListener(
        topic = FieldChangeLogTopicGroup.FIELD_CHANGE_LOG_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}",
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + FieldChangeLogTopicGroup.FIELD_CHANGE_LOG_CONSUMER_GROUP
)
public class FieldChangeLogConsumer implements RocketMQListener {

    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            ByteBuffer body = messageView.getBody();
            String messageBodyStr = StandardCharsets.UTF_8.decode(body).toString();
            SysFieldChangeLog changeLog = JSON.parseObject(messageBodyStr, SysFieldChangeLog.class);

            // 保存字段变更日志
            fieldChangeLogService.saveChangeLog(changeLog);

            log.info("【MQ-消费成功】字段变更日志消息，entity={}, field={}, operator={}",
                    changeLog.getEntityName(), changeLog.getFieldKey(), changeLog.getOperatorName());

            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("【MQ-消费失败】字段变更日志消息失败 参数：{}", messageView, e);
            if (messageView.getDeliveryAttempt() > 3) {
                log.error("【MQ-消费失败】字段变更日志消息失败次数大于3次，忽略消费");
                return ConsumeResult.SUCCESS;
            }
            return ConsumeResult.FAILURE;
        }
    }
}
