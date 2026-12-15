package com.huake.erp.hr.consumer;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.business.api.enums.BusinessMethodEnum;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.service.attendance.HrAttConfigRecalcService;
import com.huake.erp.hr.service.attendance.HrAttOperationLogService;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfigRecalcMessage;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 配置变化专用普通Outbox消费者，申请与补卡保留原链路。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Slf4j
@Service
@RocketMQMessageListener(topic = BusinessConstants.BUSINESS_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + BusinessConstants.BUSINESS_TAG_ATT_CONFIG,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + BusinessConstants.BUSINESS_ATT_CONFIG_CONSUMER_GROUP)
public class HrAttConfigRecalcConsumer implements RocketMQListener {

    @Resource
    private HrAttConfigRecalcService service;

    @Resource
    private HrAttOperationLogService operationLogService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            // 1. 验证消息方法与可信租户组织，再恢复Outbox安全身份。
            OutboxMessage outbox = OutboxMessageUtil.getOutboxMessage(messageView);
            if (BusinessMethodEnum.HANDLE_ATT_OPERATION_LOG.name().equals(outbox.getMethodName())) {
                HrAttOperationLog record = OutboxMessageUtil.getMessageBody(messageView, HrAttOperationLog.class);
                SecurityUserInfo user = JSON.parseObject(outbox.getUserInfo(), SecurityUserInfo.class);
                if (user == null || record == null || !Objects.equals(user.getTenantId(), record.getTenantId())
                        || !Objects.equals(user.getOrgId(), record.getOrgId())) {
                    return ConsumeResult.FAILURE;
                }
                HuakeSecurityContextHolder.setContext(user);
                operationLogService.consume(record);
                return ConsumeResult.SUCCESS;
            }
            if (!BusinessMethodEnum.HANDLE_ATT_CONFIG_RECALC.name().equals(outbox.getMethodName())) {
                return ConsumeResult.FAILURE;
            }
            HrAttConfigRecalcMessage message = OutboxMessageUtil.getMessageBody(messageView, HrAttConfigRecalcMessage.class);
            SecurityUserInfo user = JSON.parseObject(outbox.getUserInfo(), SecurityUserInfo.class);
            if (user == null || message == null || !Objects.equals(user.getTenantId(), message.getTenantId())
                    || !Objects.equals(user.getOrgId(), message.getOrgId())) {
                return ConsumeResult.FAILURE;
            }
            HuakeSecurityContextHolder.setContext(user);
            log.info("配置重算消费开始，orgId={}, day={}, users={}", message.getOrgId(),
                    message.getBusinessDate(), message.getUserIds() == null ? 0 : message.getUserIds().size());
            // 2. 首次部分失败由服务登记失败人员专用消息；专用消息后续失败仍由原MQ退避重投。
            service.consume(message);
            log.info("配置重算消费完成，orgId={}, day={}", message.getOrgId(), message.getBusinessDate());
            return ConsumeResult.SUCCESS;
        } catch (RuntimeException exception) {
            log.error("考勤配置重算消费失败", exception);
            return ConsumeResult.FAILURE;
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }
}
