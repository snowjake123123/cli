package com.huake.erp.mail.consumer;

import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.mail.api.constants.MailGroupTagConstants;
import com.huake.erp.mail.api.dto.EmailsAndUserIdsDto;
import com.huake.erp.mail.api.enums.MailMethodEnum;
import com.huake.erp.mail.service.MailReceiveDispenseService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 邮件接收分发服务消费者
 * 处理与邮件接收分发相关的消息
 *
 * @author 杨海生
 * @since 2025-7-22
 */
@Slf4j
@Service
@RocketMQMessageListener(
        topic = MailGroupTagConstants.MAIL_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + MailGroupTagConstants.MAIL_TGA_MAIL_RECEIVE_DISPENSE,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MailGroupTagConstants.MAIL_RECEIVE_DISPENSE_CONSUMER_GROUP
)
public class MailReceiveDispenseConsumer implements RocketMQListener {

    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            // 获取完整的OutboxMessage对象
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);
            // 获取服务类名和方法名
            String serviceClass = outboxMessage.getServiceClass();
            String methodName = outboxMessage.getMethodName();
            MailMethodEnum mailMethodEnum = MailMethodEnum.getByMethodName(outboxMessage.getMethodName());
            if (mailMethodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }

            // 根据方法名进行路由
            switch (mailMethodEnum) {
                case DELETE_CLUE_MAILS_BY_EMAILS_AND_USER_IDS:
                    EmailsAndUserIdsDto emailsAndUserIdsDto = OutboxMessageUtil.getMessageBody(messageView, EmailsAndUserIdsDto.class);
                    mailReceiveDispenseService.deleteClueMailsByEmailsAndUserIds(
                            emailsAndUserIdsDto.getEmails(), emailsAndUserIdsDto.getUserIds());
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理邮件接收分发消息失败", e);
            return ConsumeResult.FAILURE;
        }
    }
}
