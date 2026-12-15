package com.huake.erp.edm.marketing.lead.aggregation.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationResponseStatusMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationResponseStatus;
import org.springframework.stereotype.Service;

/**
 * 线索聚合Webhook返回状态配置服务
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Service
public class MarketingLeadAggregationResponseStatusService extends ServiceImpl<MarketingLeadAggregationResponseStatusMapper, MarketingLeadAggregationResponseStatus> {
}
