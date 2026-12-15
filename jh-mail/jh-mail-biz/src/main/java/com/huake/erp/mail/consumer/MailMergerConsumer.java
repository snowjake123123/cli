package com.huake.erp.mail.consumer;

import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.mail.api.constants.MailGroupTagConstants;
import com.huake.erp.mail.api.dto.ListMailMergerDto;
import com.huake.erp.mail.api.enums.MailMethodEnum;
import com.huake.erp.mail.entity.MailMerger;
import com.huake.erp.mail.service.MailMergerService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 邮件合并服务消费者
 * 处理与邮件合并相关的消息
 *
 * @author 杨海生
 * @since 2025-7-22
 */
@Slf4j
@Service
@RocketMQMessageListener(
        topic = MailGroupTagConstants.MAIL_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + MailGroupTagConstants.MAIL_TGA_MAIL_MERGER,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MailGroupTagConstants.MAIL_MERGER_CONSUMER_GROUP
)
public class MailMergerConsumer implements RocketMQListener {

    @Resource
    private MailMergerService mailMergerService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            // 获取完整的OutboxMessage对象
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);
            // 获取服务类名和方法名
            String serviceClass = outboxMessage.getServiceClass();
            String methodName = outboxMessage.getMethodName();
            MailMethodEnum mailMethodEnum = MailMethodEnum.getByEnumName(outboxMessage.getMethodName());
            if (mailMethodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }

            // 根据方法名进行路由
            switch (mailMethodEnum) {
                case SAVE_BATCH:
                    ListMailMergerDto listMailMergerDto = OutboxMessageUtil.getMessageBody(messageView, ListMailMergerDto.class);
                    List<MailMerger> mailMergers = listMailMergerDto.getMergeMails().stream().map(dto -> {
                        MailMerger m = new MailMerger();
                        BeanUtils.copyProperties(dto, m);
                        return m;
                    }).collect(Collectors.toList());
                    mailMergerService.saveBatch(mailMergers);
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理邮件合并消息失败", e);
            return ConsumeResult.FAILURE;
        }
    }
}

