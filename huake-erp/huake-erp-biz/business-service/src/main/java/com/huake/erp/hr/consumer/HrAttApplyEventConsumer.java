package com.huake.erp.hr.consumer;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.hr.service.attendance.HrAttApplyEventService;
import com.huake.erp.hr.vo.dto.attendance.HrAttApplyEventTriggerDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;

/**
 * 考勤申请可靠事件实时触发消费者。
 *
 * <p>审批事务提交后由事件服务发送触发消息，本消费者按事件 ID 领取租约并执行，
 * 与进程内兜底扫描共用同一套事件状态机；重复消费由数据库条件更新裁决，天然幂等。
 * 消息只承担实时性，丢失或解析失败均由兜底扫描补偿，不丢事件。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Slf4j
@Service
@RocketMQMessageListener(topic = BusinessConstants.HR_ATT_APPLY_EVENT_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}",
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + BusinessConstants.HR_ATT_APPLY_EVENT_CONSUMER_GROUP)
public class HrAttApplyEventConsumer implements RocketMQListener {

    @Resource
    private HrAttApplyEventService eventService;

    @Override
    public ConsumeResult consume(MessageView messageView) {
        HrAttApplyEventTriggerDto trigger;
        try {
            String body = StandardCharsets.UTF_8.decode(messageView.getBody()).toString();
            trigger = JSON.parseObject(body, HrAttApplyEventTriggerDto.class);
        } catch (Exception ex) {
            // 消息体损坏重投无意义，直接成功丢弃；对应事件由兜底扫描捞起处理。
            log.error("考勤申请事件触发消息解析失败，转由兜底扫描处理，messageView={}", messageView, ex);
            return ConsumeResult.SUCCESS;
        }
        if (trigger == null || trigger.getEventId() == null || trigger.getOrgId() == null) {
            log.warn("考勤申请事件触发消息缺少关键参数，转由兜底扫描处理，body={}", trigger);
            return ConsumeResult.SUCCESS;
        }
        log.info("收到考勤申请事件触发消息，eventId={}，eventKey={}，orgId={}，tenantId={}",
                trigger.getEventId(), trigger.getEventKey(), trigger.getOrgId(), trigger.getTenantId());
        try {
            boolean claimed = eventService.processEventNow(trigger);
            if (claimed) {
                log.info("考勤申请事件触发消息已领取，eventId={}；业务结果以事件状态为准", trigger.getEventId());
            } else {
                log.info("考勤申请事件触发消息无需本次执行，已按当前事件状态确认，eventId={}", trigger.getEventId());
            }
            return ConsumeResult.SUCCESS;
        } catch (Exception ex) {
            // 基础设施异常或领取失败后仍待处理时重投；业务异常已在processOne内转重试状态。
            log.error("考勤申请事件实时消费失败，交由 SDK 重投与兜底扫描补偿，eventId={}", trigger.getEventId(), ex);
            return ConsumeResult.FAILURE;
        }
    }
}
