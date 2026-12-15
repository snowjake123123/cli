package com.huake.erp.crm.consumer;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.business.api.dto.CrmMergeDto;
import com.huake.erp.business.api.enums.BusinessMethodEnum;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.crm.service.CrmConflictMigrationService;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.service.es.CrmFollowupEsProjectionService;
import com.huake.erp.crm.vo.CrmFollowupEsRefreshMessage;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.security.model.SecurityUserInfo;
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
        tag = "${rocketmq.push-consumer.namespace}" + BusinessConstants.BUSINESS_TGA_CUSTOMER,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + BusinessConstants.BUSINESS_CRM_CONSUMER_GROUP)
public class CustomerMessageConsumer implements RocketMQListener {

    @Resource
    private CrmConflictMigrationService crmConflictMigrationService;

    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;

    @Resource
    private CrmFollowupEsProjectionService followupEsProjectionService;

    @Resource
    private CrmCustomerEsService crmCustomerEsService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            log.info("进入消费方法" + messageView.getTopic());
            // 获取完整的OutboxMessage对象
            OutboxMessage outboxMessage = OutboxMessageUtil.getOutboxMessage(messageView);

            // 获取服务类名和方法名
            String serviceClass = outboxMessage.getServiceClass();
            String methodName = outboxMessage.getMethodName();
            BusinessMethodEnum methodEnum = BusinessMethodEnum.getByMethodName(methodName);
            if (methodEnum == null) {
                log.error("没有传递需要处理的方法。主题为：{}，tag为：{}，methodName为：{}，outboxId为：{}",
                        outboxMessage.getTopic(), outboxMessage.getTags(), outboxMessage.getMethodName(), outboxMessage.getId());
                return ConsumeResult.FAILURE;
            }
            log.info("开始处理消费" + methodEnum);
            switch (methodEnum) {
                case HANDLE_CUSTOMER_MERGE:
                    CrmMergeDto crmMergeDto = OutboxMessageUtil.getMessageBody(messageView, CrmMergeDto.class);
                    log.info("消息收到了： 合并客户 {}", JSON.toJSONString(crmMergeDto));
                    // GGXM-2285：组织本位币切换冻结窗口延后消费——客户合并迁移写 30+ 张表
                    // （含多张本位币重算表），与切换重算并发会交叉污染；
                    // 返回 FAILURE 走 MQ 重试，冻结解除后自动成功
                    if (crmMergeDto != null && crmMergeDto.getOrgId() != null
                            && baseCurrencyFreezeService.isFrozen(crmMergeDto.getOrgId())) {
                        log.warn("组织本位币切换执行中，客户合并消费延后重试，orgId = {}, mergeCustomerId = {}",
                                crmMergeDto.getOrgId(), crmMergeDto.getMergeCustomerId());
                        return ConsumeResult.FAILURE;
                    }
                    crmConflictMigrationService.handlerMigrationOrder(crmMergeDto);
                    break;
                case HANDLE_CRM_FOLLOWUP_INDEX:
                    refreshFollowupIndex(OutboxMessageUtil.getMessageBody(messageView, CrmFollowupEsRefreshMessage.class));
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

    /**
     * 使用消息中的组织上下文读取当前客户事实，执行失败交给 MQ 重试。
     */
    private void refreshFollowupIndex(CrmFollowupEsRefreshMessage message) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(message.tenantId(), message.orgId(), -1L));
        try {
            if (message.refreshCustomerDocument()) {
                // 只构建文档，写入和事实刷新由投影服务在客户锁内完成，避免重复登记消息。
                followupEsProjectionService.refresh(message.tenantId(), message.orgId(), message.customerIds(),
                        crmCustomerEsService::getAndBuildCustomersList);
            } else {
                followupEsProjectionService.refresh(message.tenantId(), message.orgId(), message.customerIds());
            }
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }
}
