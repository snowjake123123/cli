package com.huake.erp.crm.consumer;

import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.business.api.dto.CrmMailRelationDto;
import com.huake.erp.business.api.enums.BusinessMethodEnum;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.crm.service.CrmMailRelationService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Slf4j
@Service
@RocketMQMessageListener(topic = BusinessConstants.BUSINESS_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + BusinessConstants.BUSINESS_TGA_CRM_MAIL_RELATION,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + BusinessConstants.BUSINESS_CRM_MAIL_CONSUMER_GROUP)
public class CrmMailRelationConsumer implements RocketMQListener {

    @Resource
    private CrmMailRelationService crmMailRelationService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            log.info("进入消费方法" + messageView.getTopic());
            // 获取完整的OutboxMessage对象
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);

            // 获取服务类名和方法名
            String serviceClass = outboxMessage.getServiceClass();
            String methodName = outboxMessage.getMethodName();
            // 缺少路由无法通过重试恢复，确认丢弃无效消息，避免历史积压持续重试。
            if (methodName == null || methodName.isBlank()) {
                log.warn("丢弃缺少方法路由的CRM消息，topic={}，tag={}，outboxId={}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getId());
                return ConsumeResult.SUCCESS;
            }
            BusinessMethodEnum methodEnum = BusinessMethodEnum.getByMethodName(methodName);
            if (methodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            log.info("开始处理消费" + methodEnum);
            switch (methodEnum) {
                case HANDLE_CRM_MAIL_RELATION:
                    CrmMailRelationDto crmMailRelationDto = OutboxMessageUtil.getMessageBody(messageView, CrmMailRelationDto.class);
                    log.info("执行消费" + crmMailRelationDto.getEmailList());
                    crmMailRelationService.handleCrmMailRelation(crmMailRelationDto);
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            log.info("执行完消费");
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理客户信息失败", e);
            return ConsumeResult.FAILURE;
        }
    }

}
