package com.huake.erp.business.api.message;

import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.business.api.enums.BusinessMethodEnum;
import com.huake.erp.common.mq.message.MqMessage;

public class BusinessMessage extends MqMessage {
    /**
     * 复用普通Outbox通道执行考勤历史导入。
     *
     * @return 导入任务消息描述
     */
    public static BusinessMessage attendanceImport() {
        BusinessMessage message = new BusinessMessage();
        message.setTopic(BusinessConstants.BUSINESS_TOPIC);
        message.setTag(BusinessConstants.BUSINESS_TAG_ATT_IMPORT);
        message.setMethodName(BusinessMethodEnum.HANDLE_ATT_IMPORT.name());
        return message;
    }
    /**
     * 配置变化重算使用现有普通Outbox通道。
     *
     * @return 考勤配置消息描述
     */
    public static BusinessMessage attendanceConfigRecalc() {
        BusinessMessage message = new BusinessMessage();
        message.setTopic(BusinessConstants.BUSINESS_TOPIC);
        message.setTag(BusinessConstants.BUSINESS_TAG_ATT_CONFIG);
        message.setMethodName(BusinessMethodEnum.HANDLE_ATT_CONFIG_RECALC.name());
        return message;
    }

    /**
     * 考勤设置操作日志事务 Outbox 消息。
     */
    public static BusinessMessage attendanceOperationLog() {
        BusinessMessage message = new BusinessMessage();
        message.setTopic(BusinessConstants.BUSINESS_TOPIC);
        message.setTag(BusinessConstants.BUSINESS_TAG_ATT_CONFIG);
        message.setMethodName(BusinessMethodEnum.HANDLE_ATT_OPERATION_LOG.name());
        return message;
    }

    /**
     * 据业务id集合删除相关文件关联记录
     *
     * @return 文件消息
     */
    public static BusinessMessage deleteFileRelatedByObjIds() {
        BusinessMessage message = new BusinessMessage();
        message.setTopic(BusinessConstants.BUSINESS_TOPIC);
        message.setTag(BusinessConstants.BUSINESS_TGA_CRM_MAIL_RELATION);
        message.setMethodName(BusinessMethodEnum.HANDLE_CRM_MAIL_RELATION.name());
        return message;
    }

    /**
     * 客户合并消息提醒
     *
     * @return 客户合并消息提醒
     */
    public static BusinessMessage mergeCustomerMsg() {
        BusinessMessage message = new BusinessMessage();
        message.setTopic(BusinessConstants.BUSINESS_TOPIC);
        message.setTag(BusinessConstants.BUSINESS_TGA_CUSTOMER);
        message.setMethodName(BusinessMethodEnum.HANDLE_CUSTOMER_MERGE.name());
        return message;
    }

    /**
     * 复用客户业务 Outbox 通道，按客户同步待跟进事实。
     */
    public static BusinessMessage refreshCrmFollowupIndex() {
        BusinessMessage message = new BusinessMessage();
        message.setTopic(BusinessConstants.BUSINESS_TOPIC);
        message.setTag(BusinessConstants.BUSINESS_TGA_CUSTOMER);
        message.setMethodName(BusinessMethodEnum.HANDLE_CRM_FOLLOWUP_INDEX.name());
        return message;
    }
}
