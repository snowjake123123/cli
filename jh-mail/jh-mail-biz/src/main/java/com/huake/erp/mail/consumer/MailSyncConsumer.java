package com.huake.erp.mail.consumer;

import com.huake.erp.mail.constants.MailConsumerGroupConstants;
import com.huake.erp.mail.constants.MailTopicConstants;
import com.huake.erp.mail.service.MainServiceAvailabilityService;
import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.util.MessageViewUtil;
import com.huake.erp.mail.vo.MailSyncBodyVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 邮件同步消费者
 *
 * @author xiaokang
 * @since 2025-08-12
 */
@Slf4j
@Service
@RocketMQMessageListener(topic = MailTopicConstants.NEW_MAIL_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}",
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MailConsumerGroupConstants.NEW_MAIL_CONSUMER_GROUP)
public class MailSyncConsumer implements RocketMQListener {


    @Resource
    private MailReceiveRecordService mailReceiveRecordService;

    @Resource
    private MainServiceAvailabilityService mainServiceAvailabilityService;

    /**
     * 消费实时收信通知，账号换绑或同步繁忙时由 MQ 重新调度。
     *
     * @param messageView 实时收信消息
     * @return 消费确认结果
     */
    @Override
    public ConsumeResult consume(MessageView messageView) {
        log.info("开始消费实时收信消息 messageId={}", messageView.getMessageId());
        try {
            // 1. 解码兼容现有消息，确认主服务可处理后续业务事件。
            MailSyncBodyVo mailSyncBody = MessageViewUtil.getBodyObject(messageView, MailSyncBodyVo.class);
            if (!mainServiceAvailabilityService.isAvailable()) {
                log.warn("主服务不可用，实时邮件同步等待重试，messageId={}", messageView.getMessageId());
                return ConsumeResult.FAILURE;
            }

            // 2. 按账号 ID 发起同步，业务身份由数据库当前绑定决定。
            MailAccountVo messageAccount = mailSyncBody.getAccountVo();
            Long accountId = messageAccount == null ? null : messageAccount.getAccountId();
            boolean completed = mailReceiveRecordService.receiveNewMails(
                    mailSyncBody.getSecurityUserInfo(), accountId, mailSyncBody.getFolderInfos());
            log.info("实时收信消息处理结束 messageId={} accountId={} completed={}", messageView.getMessageId(), accountId, completed);
            return completed ? ConsumeResult.SUCCESS : ConsumeResult.FAILURE;
        } catch (Exception e) {
            log.error("消费实时收信消息失败 messageId={}", messageView.getMessageId(), e);
            return ConsumeResult.FAILURE;
        }
    }
}
