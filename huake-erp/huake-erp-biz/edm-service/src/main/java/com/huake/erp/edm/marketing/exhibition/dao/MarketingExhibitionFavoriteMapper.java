package com.huake.erp.edm.marketing.exhibition.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionFavorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 展会星标关系 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionFavoriteMapper extends JhBaseMapper<MarketingExhibitionFavorite> {

    /**
     * 恢复当前用户的展会星标关系。
     *
     * @param tenantId     租户 ID
     * @param orgId        组织 ID
     * @param userId       用户 ID
     * @param exhibitionId 展会 ID
     * @param favoriteTime 星标时间
     * @return 更新行数
     */
    int restoreFavorite(@Param("tenantId") Long tenantId,
                        @Param("orgId") Long orgId,
                        @Param("userId") Long userId,
                        @Param("exhibitionId") Long exhibitionId,
                        @Param("favoriteTime") Date favoriteTime);
}
