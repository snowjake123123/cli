package com.huake.erp.system.consumer;

import com.huake.erp.common.mq.message.MqUser;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.constants.SystemConstants;
import com.huake.erp.system.api.enums.SystemMethodEnum;
import com.huake.erp.system.api.vo.ReceiveMailFollowedUpReqVo;
import com.huake.erp.system.api.vo.SendEmailFollowedUpReqVo;
import com.huake.erp.system.api.vo.MailFollowupActionReqVo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Set;

/**
 * 客户待跟进公共消费者
 *
 * @author 杨海生
 * @since 2025-7-22
 */

@Slf4j
@Service
@RocketMQMessageListener(topic = SystemConstants.SYSTEM_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + SystemConstants.SYSTEM_TGA_CRM_FOLLOWED_UP,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + SystemConstants.SYSTEM_CONSUMER_GROUP)
public class CrmFollowedUpCommonConsumer implements RocketMQListener {

    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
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
            SystemMethodEnum systemMethodEnum = SystemMethodEnum.getByMethodName(methodName);
            if (systemMethodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            SecurityUserInfo user = SecurityUtil.parseUserInfo(outboxMessage.getUserInfo(), MqUser.class);
            // 根据方法名进行路由
            switch (systemMethodEnum) {
                case HANDLER_MAIL_FOLLOWUP_ACTION:
                    crmFollowedUpCommonService.handlerMailFollowupAction(
                            OutboxMessageUtil.getMessageBody(messageView, MailFollowupActionReqVo.class));
                    break;
                case HANDLER_PROCESSED_MAIL:
                    Set<String> recipientEmailList = OutboxMessageUtil.getStringSet(messageView);
                    crmFollowedUpCommonService.handlerProcessedMail(user, recipientEmailList);
                    break;
                case HANDLER_RECEIVE_MAIL_CRM_CONTACT_TIME:
                    ReceiveMailFollowedUpReqVo reqVo = OutboxMessageUtil.getMessageBody(messageView, ReceiveMailFollowedUpReqVo.class);
                    crmFollowedUpCommonService.handlerReceiveMailCrmContactTime(reqVo.getOrgId(), reqVo.getTenantId(), reqVo.getUserIds(), reqVo.getMailFollowedVos(), reqVo.isRelationCrm());
                    break;
                case HANDLER_SEND_EMAIL_CRM_CONTACT_TIME:
                    SendEmailFollowedUpReqVo sendEmailFollowedUpReqVo = OutboxMessageUtil.getMessageBody(messageView, SendEmailFollowedUpReqVo.class);
                    crmFollowedUpCommonService.handlerSendEmailCrmContactTime(sendEmailFollowedUpReqVo.getOrgId(),
                            sendEmailFollowedUpReqVo.getTenantId(), sendEmailFollowedUpReqVo.getUserId(),
                            sendEmailFollowedUpReqVo.getReceiveMailFollowedVos(), sendEmailFollowedUpReqVo.getCcMailFollowedVos(),
                            sendEmailFollowedUpReqVo.getSendDate());
                    break;
                default:
                    log.warn("未知的方法名: {}, serviceClass: {}", methodName, serviceClass);
                    break;
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("处理CRM跟进消息失败", e);
            return ConsumeResult.FAILURE;
        }
    }
}
