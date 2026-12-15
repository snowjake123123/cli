package com.huake.erp.business.api.constants;

/**
 * business中对外api常量
 */
public class BusinessConstants {
    public static final String BUSINESS_TOPIC = "BUSINESS_TOPIC";
    public static final String BUSINESS_TGA_CRM_MAIL_RELATION = "CrmMailRelationService";
    public static final String BUSINESS_CRM_MAIL_CONSUMER_GROUP = "BUSINESS_CRM_MAIL_CONSUMER_GROUP";

    // 客户消息
    public static final String BUSINESS_TGA_CUSTOMER = "CUSTOMER";
    public static final String BUSINESS_CRM_CONSUMER_GROUP = "BUSINESS_CUSTOMER_GROUP";

    // 考勤申请可靠事件实时触发消息（专用 topic，生产端 MessagePublisher 不打 tag，消费端 tag 仅用命名空间过滤）
    public static final String HR_ATT_APPLY_EVENT_TOPIC = "HR_ATT_APPLY_EVENT_TOPIC";
    public static final String HR_ATT_APPLY_EVENT_CONSUMER_GROUP = "HR_ATT_APPLY_EVENT_CONSUMER_GROUP";

    public static final String BUSINESS_TAG_ATT_CONFIG = "ATT_CONFIG";
    /**
     * 考勤历史导入可靠任务标签。
     */
    public static final String BUSINESS_TAG_ATT_IMPORT = "ATT_IMPORT";
    /**
     * 考勤历史导入消费者组。
     */
    public static final String BUSINESS_ATT_IMPORT_CONSUMER_GROUP = "BUSINESS_ATT_IMPORT_GROUP";
    public static final String BUSINESS_ATT_CONFIG_CONSUMER_GROUP = "BUSINESS_ATT_CONFIG_GROUP";

}
