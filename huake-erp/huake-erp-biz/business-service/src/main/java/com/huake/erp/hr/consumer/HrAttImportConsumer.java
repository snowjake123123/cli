package com.huake.erp.hr.consumer;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.business.api.enums.BusinessMethodEnum;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.hr.service.attendance.HrAttImportAsyncService;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchIdReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 从现有Outbox消费考勤导入批次，重复消息由来源行成功状态防重。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Slf4j
@Service
@RocketMQMessageListener(topic = BusinessConstants.BUSINESS_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + BusinessConstants.BUSINESS_TAG_ATT_IMPORT,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + BusinessConstants.BUSINESS_ATT_IMPORT_CONSUMER_GROUP)
public class HrAttImportConsumer implements RocketMQListener {
    @Resource
    private HrAttImportAsyncService importService;

    @Override
    public ConsumeResult consume(MessageView view) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        try {
            OutboxMessage outbox = OutboxMessageUtil.getOutboxMessage(view);
            if (!BusinessMethodEnum.HANDLE_ATT_IMPORT.name().equals(outbox.getMethodName())) {
                return ConsumeResult.FAILURE;
            }
            SecurityUserInfo user = JSON.parseObject(outbox.getUserInfo(), SecurityUserInfo.class);
            HrAttImportBatchIdReqVo payload = OutboxMessageUtil.getMessageBody(view, HrAttImportBatchIdReqVo.class);
            if (user == null || user.getTenantId() == null || user.getOrgId() == null || user.getUserId() == null
                    || payload == null || payload.getBatchId() == null) {
                return ConsumeResult.FAILURE;
            }
            HuakeSecurityContextHolder.setContext(user);
            SimpleUserContextHolder.setContext(SimpleUserInfo.from(user));
            importService.execute(payload.getBatchId(), SimpleUserInfo.from(user));
            return ConsumeResult.SUCCESS;
        } catch (RuntimeException exception) {
            log.error("考勤导入消费失败，等待原消息重投", exception);
            return ConsumeResult.FAILURE;
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
        }
    }
}
