package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;

/**
 * 线索聚合平台解析器
 *
 * @author 杨海生
 * @since 2026-06-17
 */
public interface MarketingLeadAggregationPlatformParser {

    boolean support(Integer sourcePlatform);

    String extractPlatformLeadId(Long sourceId, String rawPayload);

    MarketingLeadAggregationStandardLeadDto parse(Long sourceId, Integer sourcePlatform, String rawPayload);
}
