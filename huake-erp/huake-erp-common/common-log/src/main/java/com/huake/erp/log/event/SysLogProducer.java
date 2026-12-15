package com.huake.erp.log.event;

import com.huake.erp.common.mq.processor.MessagePublisher;
import com.huake.erp.model.system.entity.SysLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 系统日志消息生产者
 *
 * @author xiaokang
 * @since 2025-12-22
 */
@Slf4j
@Component
public class SysLogProducer {


    /**
     * 纯消息发送器
     */
    @Resource
    private MessagePublisher messagePublisher;

    public void publishLog(SysLog sysLog) {
        messagePublisher.publish(sysLog, SysLogTopicGroup.SYS_LOG_TOPIC);
        log.info("【MQ-投递成功】系统日志消息，sysLog={}", sysLog);
    }


}
