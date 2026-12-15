package com.huake.erp.mail.consumer;

import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.mail.api.constants.MailGroupTagConstants;
import com.huake.erp.mail.api.enums.MailMethodEnum;
import com.huake.erp.mail.entity.MailRecipientsSuggest;
import com.huake.erp.mail.service.MailRecipientsSuggestService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 收件人联想消息消费者
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Slf4j
@Service
@RocketMQMessageListener(
        topic = MailGroupTagConstants.MAIL_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + MailGroupTagConstants.MAIL_TGA_MAIL_RECIPIENT_SUGGEST,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MailGroupTagConstants.MAIL_RECIPIENT_SUGGEST_CONSUMER_GROUP
)
public class MailRecipientsSuggestConsumer implements RocketMQListener {

    private final MailRecipientsSuggestService mailRecipientsSuggestService;

    public MailRecipientsSuggestConsumer(MailRecipientsSuggestService mailRecipientsSuggestService) {
        this.mailRecipientsSuggestService = mailRecipientsSuggestService;
    }

    /**
     * 消费收件人联想批量更新消息
     *
     * @param messageView MQ消息
     * @return 消费结果
     */
    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);
            MailMethodEnum method = MailMethodEnum.getByEnumName(outboxMessage.getMethodName());
            if (MailMethodEnum.UPSERT_RECIPIENT_SUGGEST_BATCH != method) {
                log.error("收件人联想消息方法不匹配, methodName={}, outboxId={}",
                        outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }

            List<MailRecipientsSuggest> suggestList = OutboxMessageUtil.getObjectList(
                    messageView, MailRecipientsSuggest.class);
            mailRecipientsSuggestService.upsertSuggestionBatch(suggestList);
            log.info("收件人联想消息消费成功, outboxId={}, size={}",
                    outboxMessage.getId(), suggestList.size());
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("收件人联想消息消费失败, messageId={}", messageView.getMessageId(), e);
            return ConsumeResult.FAILURE;
        }
    }
}
