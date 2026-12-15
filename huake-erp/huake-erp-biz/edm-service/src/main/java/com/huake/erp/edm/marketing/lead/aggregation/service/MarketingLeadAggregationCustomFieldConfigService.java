package com.huake.erp.edm.marketing.lead.aggregation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationCustomFieldConfigMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationCustomFieldConfig;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 官网自定义配置信息 服务实现类
 *
 * @author heyangyang
 * @since 2026-08-03
 */
@Service
public class MarketingLeadAggregationCustomFieldConfigService extends ServiceImpl<MarketingLeadAggregationCustomFieldConfigMapper, MarketingLeadAggregationCustomFieldConfig> {

    /**
     * 根据来源配置id获取来源信息
     *
     * @param sourceId 来源id
     * @return 官网自定因配置映射
     */
    public List<MarketingLeadAggregationCustomFieldConfig> getBySourceId(Long sourceId) {
        if (Objects.isNull(sourceId)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<MarketingLeadAggregationCustomFieldConfig> queryWrapper = new LambdaQueryWrapper<MarketingLeadAggregationCustomFieldConfig>()
                .eq(MarketingLeadAggregationCustomFieldConfig::getSourceId, sourceId);
        return list(queryWrapper);
    }
}
