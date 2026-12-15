package com.huake.erp.mail.consumer;

import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.mail.api.constants.MailGroupTagConstants;
import com.huake.erp.mail.api.dto.MassSingleShowSendDto;
import com.huake.erp.mail.api.enums.MailMethodEnum;
import com.huake.erp.mail.service.IMailSendService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 邮件发送服务消费者
 * <p>
 * 处理群发单显异步发送消息：逐收件人单独发送(互不可见)，每封发送后立即落库明细，
 * 记录收件人、发送时间、发送状态，并具备失败重试机制。普通邮件不经过此消费者。
 *
 * @author xiaokang
 * @since 2026-07-03
 */
@Slf4j
@Service
@RocketMQMessageListener(
        topic = MailGroupTagConstants.MAIL_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + MailGroupTagConstants.MAIL_TGA_MAIL_SEND,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MailGroupTagConstants.MAIL_SEND_CONSUMER_GROUP
)
public class MailSendConsumer implements RocketMQListener {

    @Resource
    private IMailSendService mailSendService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);
            String serviceClass = outboxMessage.getServiceClass();
            String methodName = outboxMessage.getMethodName();
            MailMethodEnum mailMethodEnum = MailMethodEnum.getByEnumName(methodName);
            if (mailMethodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), methodName, outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            switch (mailMethodEnum) {
                case SEND_MASS_SINGLE_SHOW:
                    MassSingleShowSendDto dto = OutboxMessageUtil.getMessageBody(messageView, MassSingleShowSendDto.class);
                    mailSendService.sendMassSingleShowAsync(dto);
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理群发单显异步发送消息失败", e);
            return ConsumeResult.FAILURE;
        }
    }
}
