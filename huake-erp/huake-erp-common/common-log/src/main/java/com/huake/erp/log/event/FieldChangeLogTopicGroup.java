package com.huake.erp.log.event;

/**
 * 字段变更日志主题和消费组配置
 *
 * @author xiaokang
 * @since 2026-01-13
 */
public interface FieldChangeLogTopicGroup {

    /**
     * 字段变更日志主题
     */
    String FIELD_CHANGE_LOG_TOPIC = "FIELD_CHANGE_LOG_TOPIC";

    /**
     * 字段变更日志消费组
     */
    String FIELD_CHANGE_LOG_CONSUMER_GROUP = "FIELD_CHANGE_LOG_CONSUMER_GROUP";
}
