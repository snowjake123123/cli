package com.huake.erp.edm.marketing.lead.aggregation.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationResponseStatus;
import org.apache.ibatis.annotations.Mapper;

/**
 * 线索聚合Webhook返回状态配置Mapper
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Mapper
public interface MarketingLeadAggregationResponseStatusMapper extends BaseMapper<MarketingLeadAggregationResponseStatus> {
}
