package com.huake.erp.edm.marketing.lead.aggregation.consumer;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.edm.marketing.lead.aggregation.constants.MarketingLeadAggregationMqConstants;
import com.huake.erp.edm.marketing.lead.aggregation.enums.MarketingLeadAggregationMethodEnum;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationFailReasonService;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationImportProcessService;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationImportMessageDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 线索聚合导入消费者
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Slf4j
@Service
@RocketMQMessageListener(topic = MarketingLeadAggregationMqConstants.MARKETING_LEAD_AGGREGATION_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + MarketingLeadAggregationMqConstants.MARKETING_LEAD_AGGREGATION_IMPORT_TAG,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + MarketingLeadAggregationMqConstants.MARKETING_LEAD_AGGREGATION_IMPORT_CONSUMER_GROUP)
public class MarketingLeadAggregationConsumer implements RocketMQListener {

    private static final int DEFAULT_MAX_DELIVERY_ATTEMPT = 3;
    /**
     * 阿里云 RocketMQ 默认最大重试 16 次，加上首次投递共 17 次。
     */
    private static final int TRANSIENT_REMOTE_MAX_DELIVERY_ATTEMPT = 17;

    @Resource
    private MarketingLeadAggregationImportProcessService importProcessService;

    @Resource
    private MarketingLeadAggregationFailReasonService failReasonService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        MarketingLeadAggregationImportMessageDto messageDto = null;
        try {
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);
            MarketingLeadAggregationMethodEnum methodEnum = MarketingLeadAggregationMethodEnum.getByMethodName(outboxMessage.getMethodName());
            if (methodEnum == null) {
                log.error("线索聚合消费方法不存在, topic={}, tag={}, methodName={}, outboxId={}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            messageDto = OutboxMessageUtil.getMessageBody(messageView, MarketingLeadAggregationImportMessageDto.class);
            // GGXM-2285：组织本位币切换冻结窗口延后导入——冻结组织直接 FAILURE 等 MQ 重试，
            // 不进入下方 catch 的失败计数/终态标记，冻结解除后自动成功（冻结窗口为分钟级，
            // 超出 MQ 重试上限会进死信需人工处理）；edm-service 无法注入 business-service 的
            // 冻结服务，按冻结 Redis 标记直查（Redis-only：极端丢数据时漏拦，切换批次
            // 状态为最终事实源）
            if (messageDto != null && messageDto.getOrgId() != null
                    && RedisUtil.strExistKey(SecCacheKey.ORG_BASE_CURRENCY_SWITCH_FROZEN + messageDto.getOrgId())) {
                log.warn("组织本位币切换执行中，线索聚合导入延后重试，orgId = {}, outboxId = {}",
                        messageDto.getOrgId(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            if (MarketingLeadAggregationMethodEnum.IMPORT_RECEIVE_LEAD.equals(methodEnum)) {
                importProcessService.importReceiveLead(messageDto, messageView.getDeliveryAttempt());
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception ex) {
            int deliveryAttempt = messageView.getDeliveryAttempt();
            log.error("线索聚合导入消费失败, deliveryAttempt={}, message={}", deliveryAttempt, messageDto, ex);
            String rawFailReason = failReasonService.buildRawFailReason(ex);
            if (failReasonService.isNonRetryable(ex)) {
                importProcessService.markFailedAfterRetry(messageDto, deliveryAttempt, rawFailReason);
                return ConsumeResult.SUCCESS;
            }

            boolean transientRemoteException = failReasonService.isTransientRemoteException(ex);
            int maxDeliveryAttempt = transientRemoteException
                    ? TRANSIENT_REMOTE_MAX_DELIVERY_ATTEMPT
                    : DEFAULT_MAX_DELIVERY_ATTEMPT;
            if (deliveryAttempt >= maxDeliveryAttempt) {
                importProcessService.markFailedAfterRetry(messageDto, deliveryAttempt, rawFailReason);
                return ConsumeResult.SUCCESS;
            }
            log.warn("线索聚合导入等待 MQ 重试, deliveryAttempt={}, maxDeliveryAttempt={}, transientRemoteException={}",
                    deliveryAttempt, maxDeliveryAttempt, transientRemoteException);
            return ConsumeResult.FAILURE;
        }
    }
}
