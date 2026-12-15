package com.huake.erp.edm.marketing.lead.aggregation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationSyncHistoryMapper;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSyncHistory;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Objects;

/**
 * 线索聚合同步历史记录服务
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Service
public class MarketingLeadAggregationSyncHistoryService extends ServiceImpl<MarketingLeadAggregationSyncHistoryMapper, MarketingLeadAggregationSyncHistory> {

    /**
     * 每个来源仅保留一条同步历史记录，作为下次同步的依据。
     */
    public Date getCurrentSyncSuccessTime(Long sourceId) {
        MarketingLeadAggregationSyncHistory syncHistory = getBySourceId(sourceId);
        return Objects.isNull(syncHistory) ? null : syncHistory.getSyncSuccessTime();
    }

    public void saveCurrentSyncSuccessTime(Long sourceId, Long tenantId, Date syncSuccessTime) {
        MarketingLeadAggregationSyncHistory existingSyncHistory = getBySourceId(sourceId);
        Date now = new Date();
        if (Objects.nonNull(existingSyncHistory)) {
            update(new LambdaUpdateWrapper<MarketingLeadAggregationSyncHistory>()
                    .eq(MarketingLeadAggregationSyncHistory::getHistoryId, existingSyncHistory.getHistoryId())
                    .set(MarketingLeadAggregationSyncHistory::getSyncSuccessTime, syncSuccessTime)
                    .set(MarketingLeadAggregationSyncHistory::getUpdateBy, CommonConstants.SYSTEM_BY)
                    .set(MarketingLeadAggregationSyncHistory::getUpdateTime, now));
            return;
        }
        MarketingLeadAggregationSyncHistory syncHistory = new MarketingLeadAggregationSyncHistory();
        syncHistory.setSourceId(sourceId);
        syncHistory.setTenantId(tenantId);
        syncHistory.setSyncSuccessTime(syncSuccessTime);
        syncHistory.setCreateBy(CommonConstants.SYSTEM_BY);
        syncHistory.setCreateTime(now);
        save(syncHistory);
    }

    private MarketingLeadAggregationSyncHistory getBySourceId(Long sourceId) {
        return getOne(new LambdaQueryWrapper<MarketingLeadAggregationSyncHistory>()
                .eq(MarketingLeadAggregationSyncHistory::getSourceId, sourceId)
                .last("LIMIT 1"));
    }
}
