package com.huake.erp.edm.marketing.exhibition.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOptionRel;
import com.huake.erp.model.edm.vo.marketing.exhibition.dto.MarketingExhibitionOptionRelDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 展会公共选项关系 Mapper。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Mapper
public interface MarketingExhibitionOptionRelMapper extends JhBaseMapper<MarketingExhibitionOptionRel> {

    /**
     * 批量查询展会选项关系。
     *
     * @param exhibitionIds 展会 ID 集合
     * @return 展会选项关系
     */
    List<MarketingExhibitionOptionRelDto> listByExhibitionIds(@Param("exhibitionIds") List<Long> exhibitionIds);

    /**
     * 恢复展会公共选项关系，避免逻辑删除记录与唯一索引冲突。
     *
     * @param exhibitionId 展会 ID
     * @param optionType   选项类型
     * @param optionId     选项 ID
     * @param optionName   选项名称快照
     * @param orgId        组织 ID
     * @return 更新行数
     */
    int restoreRelation(@Param("exhibitionId") Long exhibitionId,
                        @Param("optionType") Integer optionType,
                        @Param("optionId") Long optionId,
                        @Param("optionName") String optionName,
                        @Param("orgId") Long orgId);
}
