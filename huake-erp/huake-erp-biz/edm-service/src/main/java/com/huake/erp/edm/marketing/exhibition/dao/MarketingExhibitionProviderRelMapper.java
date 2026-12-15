package com.huake.erp.edm.marketing.exhibition.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionProviderRel;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 我的展会服务商关系 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionProviderRelMapper extends JhBaseMapper<MarketingExhibitionProviderRel> {

    /**
     * 查询当前组织展会服务商。
     *
     * @param exhibitionId 展会 ID
     * @param sessionIds   届次 ID 集合
     * @param tenantId     租户 ID
     * @param orgId        组织 ID
     * @return 服务商列表
     */
    List<MarketingExhibitionMineProviderRespVo> listProviders(@Param("exhibitionId") Long exhibitionId,
                                                              @Param("sessionIds") List<Long> sessionIds,
                                                              @Param("tenantId") Long tenantId,
                                                              @Param("orgId") Long orgId);

    /**
     * 恢复我的展会服务商关系。
     *
     * @param item 服务商维护记录
     * @return 更新行数
     */
    int restoreProvider(@Param("item") MarketingExhibitionProviderRel item,
                        @Param("tenantId") Long tenantId,
                        @Param("orgId") Long orgId);
}
