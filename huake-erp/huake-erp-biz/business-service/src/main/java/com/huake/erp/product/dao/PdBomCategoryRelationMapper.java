package com.huake.erp.product.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.product.entity.PdBomCategoryRelation;
import com.huake.erp.product.vo.resp.PdBomCategoryRelationRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * bom 分类关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Mapper
public interface PdBomCategoryRelationMapper extends JhBaseMapper<PdBomCategoryRelation> {

    /**
     * 根据bomIdList查询分类名称
     *
     * @param bomIdList BOM清单id
     * @return 分类名称
     */
    List<PdBomCategoryRelationRespVo> selectCategoryName(@Param("bomIdList") List<Long> bomIdList);

    /**
     * 统计分类被未删除的 BOM 引用的数量
     *
     * @param categoryIds 分类id集合
     * @return 引用数量
     */
    Long countByCategoryIdsExcludeDeletedBom(@Param("categoryIds") List<Long> categoryIds);
}
