package com.huake.erp.i18n.constant.crm;

/**
 * 客户类型
 *
 * @author heyangyang
 * @since 2025-09-26
 */

public interface I18nCrmConstant {

    /**
     * 上级指导
     */
    String CRM_SUPERIOR_GUIDANCE = "crm.guidance.suggestions";

    /**
     * 未成交客户,{day}天无跟进
     */
    String CRM_FOLLOWUP_UNCONVERTED_NO_ACTION_IN_DAYS = "crm.followup.unconverted.no_action_in_days";

    /**
     * 已成交客户,{day}天无跟进
     */
    String CRM_FOLLOWUP_CONVERTED_NO_ACTION_IN_DAYS = "crm.followup.converted.no_action_in_days";

    /**
     * 未成交客户,{day}天未下单
     */
    String CRM_ORDER_UNCONVERTED_NO_ORDER_IN_DAYS = "crm.order.unconverted.no_order_in_days";

    /**
     * 已成交客户,{day}天未下单
     */
    String CRM_ORDER_CONVERTED_NO_ORDER_IN_DAYS = "crm.order.converted.no_order_in_days";

    /**
     * 新增客户,{day}天建档未跟进
     */
    String CRM_RECORD_NEW_CUSTOMER_NO_FOLLOWUP_IN_DAYS = "crm.record.new_customer.no_followup_in_days";

    /**
     * 该客户有未处理邮件
     */
    String CRM_ALERT_HAS_UNREAD_EMAIL = "crm.alert.has_unread_email";

    /**
     * 该客户有日程安排
     */
    String CRM_ALERT_HAS_SCHEDULED_EVENT = "crm.alert.has_scheduled_event";

    /**
     * 私海客户库容超出限制
     */
    String CRM_PRIVATE_SEA_STORAGE_CAPACITY_EXCEEDED = "crm.private.sea.storage.capacity.exceeded";

    /**
     *  私海客户
     */
    String CRM_CUSTOMER_STATUS_PRIVATE_SEA = "crm.customer.status.private.sea";

    /**
     * 私海
     */
    String CRM_CUSTOMER_STATUS_PRIVATE_SEA_SHORT = "crm.customer.status.private.sea.short";

    /**
     * 公海客户
     */
    String CRM_CUSTOMER_STATUS_PUBLIC = "crm.customer.status.public";

    /**
     * 客户池
     */
    String CRM_CUSTOMER_STATUS_CUSTOMER_POOL = "crm.customer.status.customer.pool";

    /**
     * 黑名单
     */
    String CRM_CUSTOMER_STATUS_BLACK_LIST = "crm.customer.status.black.list";

    /**
     * 未成交
     */
    String CRM_DEAL_STATUS_UNCONVERTED = "crm.deal.status.unconverted";

    /**
     * 已成交
     */
    String CRM_DEAL_STATUS_CONVERTED = "crm.deal.status.converted";

}
