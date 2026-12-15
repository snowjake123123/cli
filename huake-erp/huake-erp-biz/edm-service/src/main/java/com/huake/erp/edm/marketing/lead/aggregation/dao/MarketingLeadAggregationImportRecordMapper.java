package com.huake.erp.edm.marketing.lead.aggregation.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationImportRecord;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationImportRecordPageReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationImportRecordPageRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationImportRecordStatRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 线索聚合导入记录Mapper
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Mapper
public interface MarketingLeadAggregationImportRecordMapper extends BaseMapper<MarketingLeadAggregationImportRecord> {

    Page<MarketingLeadAggregationImportRecordPageRespVo> selectImportRecordPage(Page<MarketingLeadAggregationImportRecordPageRespVo> page,
                                                                                @Param("reqVo") MarketingLeadAggregationImportRecordPageReqVo reqVo);

    MarketingLeadAggregationImportRecordStatRespVo selectStat(@Param("orgId") Long orgId,
                                                              @Param("sourceId") Long sourceId);
}
