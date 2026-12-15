package com.huake.erp.edm.marketing.lead.aggregation.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePageReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourcePageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 线索聚合来源配置Mapper
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Mapper
public interface MarketingLeadAggregationSourceMapper extends BaseMapper<MarketingLeadAggregationSource> {

    @AccessControl
    Page<MarketingLeadAggregationSourcePageRespVo> selectSourcePage(Page<MarketingLeadAggregationSourcePageRespVo> page,
                                                                    @Param("reqVo") MarketingLeadAggregationSourcePageReqVo reqVo);

    MarketingLeadAggregationSourceDetailRespVo selectDetail(@Param("sourceId") Long sourceId,
                                                            @Param("orgId") Long orgId);

    Long countBySourceName(@Param("sourceName") String sourceName,
                           @Param("orgId") Long orgId,
                           @Param("excludeSourceId") Long excludeSourceId);

    List<MarketingLeadAggregationSource> selectPullableDouyinSources(@Param("sourceId") Long sourceId,
                                                                     @Param("douyinPlatform") Integer douyinPlatform,
                                                                     @Param("deleteFlag") Integer deleteFlag);

    int updateLastReceiveTimeQuietly(@Param("sourceId") Long sourceId,
                                     @Param("tenantId") Long tenantId,
                                     @Param("receiveTime") Date receiveTime,
                                     @Param("deleteFlag") Integer deleteFlag);

    int updateImportResultQuietly(@Param("sourceId") Long sourceId,
                                  @Param("resultStatus") Integer resultStatus,
                                  @Param("successTime") Date successTime);

    int updateConfigCheckStatusQuietly(@Param("sourceId") Long sourceId,
                                       @Param("tenantId") Long tenantId,
                                       @Param("configCheckStatus") Integer configCheckStatus,
                                       @Param("configCheckFailReason") String configCheckFailReason,
                                       @Param("configCheckTime") Date configCheckTime,
                                       @Param("deleteFlag") Integer deleteFlag);

}
