package com.huake.erp.edm.marketing.lead.aggregation.message;

import com.huake.erp.common.mq.message.MqMessage;
import com.huake.erp.edm.marketing.lead.aggregation.constants.MarketingLeadAggregationMqConstants;
import com.huake.erp.edm.marketing.lead.aggregation.enums.MarketingLeadAggregationMethodEnum;

/**
 * 线索聚合MQ消息
 *
 * @author 杨海生
 * @since 2026-06-16
 */
public class MarketingLeadAggregationMessage extends MqMessage {

    public static MarketingLeadAggregationMessage importReceiveLead() {
        MarketingLeadAggregationMessage message = new MarketingLeadAggregationMessage();
        message.setTopic(MarketingLeadAggregationMqConstants.MARKETING_LEAD_AGGREGATION_TOPIC);
        message.setTag(MarketingLeadAggregationMqConstants.MARKETING_LEAD_AGGREGATION_IMPORT_TAG);
        message.setMethodName(MarketingLeadAggregationMethodEnum.IMPORT_RECEIVE_LEAD.name());
        return message;
    }
}
