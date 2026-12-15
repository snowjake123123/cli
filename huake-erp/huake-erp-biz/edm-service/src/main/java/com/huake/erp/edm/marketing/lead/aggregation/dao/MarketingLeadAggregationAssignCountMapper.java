package com.huake.erp.edm.marketing.lead.aggregation.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationAssignCount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 线索聚合分配计数Mapper
 *
 * @author 杨海生
 * @since 2026-06-18
 */
@Mapper
public interface MarketingLeadAggregationAssignCountMapper extends BaseMapper<MarketingLeadAggregationAssignCount> {

    Long selectAssignCount(@Param("sourceId") Long sourceId,
                           @Param("assignType") Integer assignType,
                           @Param("orgId") Long orgId);

    int incrementAssignCount(MarketingLeadAggregationAssignCount assignCount);

    int upsertAssignCountNoLess(MarketingLeadAggregationAssignCount assignCount);
}
