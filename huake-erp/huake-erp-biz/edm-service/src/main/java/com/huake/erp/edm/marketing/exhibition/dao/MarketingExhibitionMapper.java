package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMinePageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSelectPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFunnelRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSelectRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 展会目录 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionMapper extends JhBaseMapper<MarketingExhibition> {

    /**
     * 查询展会目录分页。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 展会目录分页
     */
    Page<MarketingExhibitionPageRespVo> findPage(Page<MarketingExhibitionPageRespVo> page,
                                                 @Param("reqVo") MarketingExhibitionPageReqVo reqVo);

    /**
     * 查询展会下拉分页。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 展会下拉分页
     */
    Page<MarketingExhibitionSelectRespVo> findSelectPage(Page<MarketingExhibitionSelectRespVo> page,
                                                         @Param("reqVo") MarketingExhibitionSelectPageReqVo reqVo);

    /**
     * 查询我的展会分页。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 我的展会分页
     */
    Page<MarketingExhibitionPageRespVo> findMinePage(Page<MarketingExhibitionPageRespVo> page,
                                                     @Param("reqVo") MarketingExhibitionMinePageReqVo reqVo);

    /**
     * 查询我的展会国家/城市漏斗。
     *
     * @param page            分页参数
     * @param reqVo           查询条件
     * @param priorityCityIds 优先排序的城市 ID
     * @return 漏斗分页
     */
    Page<MarketingExhibitionFunnelRespVo> findMineLocationFunnel(Page<MarketingExhibitionFunnelRespVo> page,
                                                                  @Param("reqVo") MarketingExhibitionMinePageReqVo reqVo,
                                                                  @Param("priorityCityIds") List<Long> priorityCityIds);

    /**
     * 查询类别或频次漏斗。
     *
     * @param page              分页参数
     * @param reqVo             查询条件
     * @param optionType        选项类型
     * @param priorityOptionIds 优先排序的选项 ID
     * @return 漏斗分页
     */
    Page<MarketingExhibitionFunnelRespVo> findOptionFunnel(Page<MarketingExhibitionFunnelRespVo> page,
                                                           @Param("reqVo") MarketingExhibitionPageReqVo reqVo,
                                                           @Param("optionType") Integer optionType,
                                                           @Param("priorityOptionIds") List<Long> priorityOptionIds);

    /**
     * 统计全租户展会星标引用数量。
     *
     * @param exhibitionId 展会 ID
     * @return 引用数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Long countFavoriteReference(@Param("exhibitionId") Long exhibitionId);

    /**
     * 统计全租户参展计划引用数量。
     *
     * @param exhibitionId 展会 ID
     * @return 引用数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Long countPlanReference(@Param("exhibitionId") Long exhibitionId);
}
