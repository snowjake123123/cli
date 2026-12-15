package com.huake.erp.edm.marketing.exhibition.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlan;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 参展计划 Mapper。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Mapper
public interface MarketingExhibitionPlanMapper extends JhBaseMapper<MarketingExhibitionPlan> {

    /**
     * 分页查询参展计划，数据权限由 Service 按授权范围集合过滤：
     * 负责人、创建人或参展人员命中授权集合（含各自身属上级配置范围）即可见。
     *
     * @param page  分页参数
     * @param reqVo 查询条件（params 中携带 scopeUserIds 授权用户ID集合）
     * @return 参展计划分页
     */
    Page<MarketingExhibitionPlanPageRespVo> findPage(Page<MarketingExhibitionPlanPageRespVo> page,
                                                     @Param("reqVo") MarketingExhibitionPlanPageReqVo reqVo);

    /**
     * 查询参展计划负责人漏斗，数据权限口径与分页查询一致。
     *
     * @param objectPage 分页参数
     * @param reqVo      查询条件（params 中携带 scopeUserIds 授权用户ID集合）
     * @return 负责人漏斗
     */
    Page<UserIdName> ownerFunnel(Page<Object> objectPage, @Param("reqVo") MarketingExhibitionPlanPageReqVo reqVo);
}
