package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSession;
import com.huake.erp.model.edm.vo.marketing.exhibition.dto.MarketingExhibitionLatestSessionDto;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionListRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 展会届次 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionSessionMapper extends JhBaseMapper<MarketingExhibitionSession> {

    /**
     * 批量查询每个展会的最新届次。
     *
     * @param exhibitionIds 展会 ID 集合
     * @return 最新届次集合
     */
    List<MarketingExhibitionLatestSessionDto> listLatestByExhibitionIds(@Param("exhibitionIds") List<Long> exhibitionIds);

    /**
     * 查询展会届次列表。
     *
     * @param exhibitionId 展会 ID
     * @return 届次列表
     */
    List<MarketingExhibitionSessionListRespVo> listByExhibitionId(@Param("exhibitionId") Long exhibitionId);

    /**
     * 查询届次详情主体。
     *
     * @param sessionId 届次 ID
     * @return 届次详情
     */
    MarketingExhibitionSessionDetailRespVo detail(@Param("sessionId") Long sessionId);

    /**
     * 统计全租户参展计划届次引用数量。
     *
     * @param exhibitionId 展会 ID
     * @param sessionIds   届次 ID 集合
     * @return 引用数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Long countPlanReferenceBySessionIds(@Param("exhibitionId") Long exhibitionId, @Param("sessionIds") List<Long> sessionIds);
}
