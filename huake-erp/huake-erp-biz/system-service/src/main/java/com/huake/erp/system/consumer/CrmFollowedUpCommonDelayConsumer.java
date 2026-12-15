package com.huake.erp.system.consumer;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.security.model.SecurityUserInfo;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import com.huake.erp.model.system.vo.req.SysScheduleCrmInfoMsgVo;
import com.huake.erp.system.api.constants.SystemConstants;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.SysDelayMessageService;
import com.huake.erp.system.service.SysScheduleInfoService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.core.RocketMQListener;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * RocketMQ延迟消息消费者示例
 * <p>
 * 演示如何消费延迟消息
 * 延迟消息的消费方式与普通消息完全相同，不需要特殊处理
 *
 * @author heyangyang
 * @since 2025-12-16
 */
@Slf4j
@Service
@RocketMQMessageListener(
        topic = SystemConstants.SYSTEM_DELAY_TOPIC,
        tag = "${rocketmq.push-consumer.namespace}" + SystemConstants.SYSTEM_TAG_DELAY_CRM_SCHEDULE_FOLLOW_UP,
        consumerGroup = "${rocketmq.push-consumer.namespace}-" + SystemConstants.SYSTEM_DELAY_CONSUMER_GROUP
)
public class CrmFollowedUpCommonDelayConsumer implements RocketMQListener {

    @Resource
    private SysScheduleInfoService sysScheduleInfoService;
    @Resource
    private SysDelayMessageService sysDelayMessageService;
    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;

    private static final String LOG_PREFIX = "CrmFollowedUpCommonDelayConsumer:";

    @Override
    public ConsumeResult consume(MessageView messageView) {
        try {
            // 获取消息内容
            String messageBody = StandardCharsets.UTF_8.decode(messageView.getBody()).toString();

            // 获取消息标签
            String tag = messageView.getTag().orElse("");

            // 获取消息属性（可以从属性中获取延迟相关信息）
            log.info("{} 收到延迟消息 - Topic: {}, Tag: {}, MessageId: {}, 消费时间: {}, 消息内容: {}",
                    LOG_PREFIX,
                    messageView.getTopic(),
                    tag,
                    messageView.getMessageId(),
                    new Date(),
                    messageBody);

            handlerDelayMessage(messageBody);

            return ConsumeResult.SUCCESS;
        } catch (Exception e) {
            log.error("{} 消费延迟消息失败", LOG_PREFIX, e);
            return ConsumeResult.FAILURE;
        }
    }

    /**
     * 处理日程消息
     *
     * @param messageBody 消息内容
     */
    private void handlerDelayMessage(String messageBody) {
        if (StringUtils.isBlank(messageBody)) {
            log.warn("{} 日程消息内容为空", LOG_PREFIX);
            return;
        }

        SysScheduleCrmInfoMsgVo msgVo = JSON.parseObject(messageBody, SysScheduleCrmInfoMsgVo.class);
        if (Objects.isNull(msgVo)) {
            log.warn("{} 日程消息转换失败", LOG_PREFIX);
            return;
        }

        if (ObjectUtil.hasNull(msgVo.getUpdateTime(), msgVo.getCalendarTime(), msgVo.getUserIds())) {
            log.warn("{} 日程消费时间{}不存在 或者 参与人{}不存在 或者 更新时间不存在：{} ", LOG_PREFIX, msgVo.getCalendarTime(), msgVo.getUserIds(), msgVo.getUpdateTime());
            return;
        }

        if (msgVo.getTenantId() == null || msgVo.getOrgId() == null) {
            log.warn("{} 旧日程消息缺少租户组织，由日扫描按当前执行窗口重算，scheduleId={}", LOG_PREFIX, msgVo.getScheduleId());
            return;
        }
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(msgVo.getTenantId(), msgVo.getOrgId(), -1L));
        try {
            SysScheduleInfo scheduleInfo = sysScheduleInfoService.getBaseMapper().queryById(msgVo.getScheduleId());
            if (Objects.isNull(scheduleInfo)) {
                log.info("{} 日程已删除,不在进行后续操作", LOG_PREFIX);
                return;
            }

            // 只比较到秒级别，忽略毫秒部分
            if (DateUtils.truncate(msgVo.getUpdateTime(), Calendar.SECOND).compareTo(DateUtils.truncate(scheduleInfo.getUpdateTime(), Calendar.SECOND)) != 0) {
                log.info("{} 日程已更新,不在进行后续操作", LOG_PREFIX);
                return;
            }

            // 已达到消费时间 消费时间是 截止日期往前推24小时 进行数据消费
            if (msgVo.getCalendarTime().compareTo(new Date()) <= 0) {
                crmFollowedUpCommonService.refreshScheduleFollowupItems(msgVo.getOrgId(), msgVo.getTenantId(),
                        List.of(msgVo.getScheduleId()));
                log.info("{} 执行了因日程,客户进入待跟进操作", LOG_PREFIX);
                return;
            }

            // 重新发送消息 直到达到了消费时间为止
            sysDelayMessageService.sendDelayMessageByMessage(SystemConstants.SYSTEM_TAG_DELAY_CRM_SCHEDULE_FOLLOW_UP, msgVo, msgVo.getCalendarTime());
            log.info("{} 重新发送了消息", LOG_PREFIX);
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }
}
