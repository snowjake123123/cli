package com.huake.erp.log.event;

import com.huake.erp.common.mq.processor.MessagePublisher;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 字段变更日志消息生产者
 * 负责将字段变更日志发送到消息队列
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
@Component
public class FieldChangeLogProducer {

    /**
     * 纯消息发送器
     */
    @Resource
    private MessagePublisher messagePublisher;

    /**
     * 异步发布字段变更日志（批量）
     *
     * @param logs 字段变更日志列表
     */
    public void publishLogs(List<SysFieldChangeLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return;
        }

        for (SysFieldChangeLog changeLog : logs) {
            try {
                messagePublisher.publish(changeLog, FieldChangeLogTopicGroup.FIELD_CHANGE_LOG_TOPIC);
                log.info("【MQ-投递成功】字段变更日志消息，entity={}, field={}, oldValue={}, newValue={}",
                        changeLog.getEntityName(), changeLog.getFieldKey(), changeLog.getOldValue(), changeLog.getNewValue());
            } catch (Exception e) {
                log.error("【MQ-投递失败】字段变更日志消息", e);
            }
        }
    }
}
