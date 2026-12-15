package com.huake.erp.edm.marketing.exhibition.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionTagRel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 展会标签关系 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionTagRelMapper extends JhBaseMapper<MarketingExhibitionTagRel> {

    /**
     * 恢复当前组织展会标签关系。
     *
     * @param tenantId     租户 ID
     * @param orgId        组织 ID
     * @param exhibitionId 展会 ID
     * @param tagId        标签 ID
     * @param tagScope     标签范围
     * @return 更新行数
     */
    int restoreRelation(@Param("tenantId") Long tenantId,
                        @Param("orgId") Long orgId,
                        @Param("exhibitionId") Long exhibitionId,
                        @Param("tagId") Long tagId,
                        @Param("tagScope") Integer tagScope);
}
