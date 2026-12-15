package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoDocumentCategoryAssociation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文档分类关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Mapper
public interface CoDocumentCategoryAssociationMapper extends BaseMapper<CoDocumentCategoryAssociation> {

    /**
     * 获取分类下正常档案的数据
     *
     * @param categoryIds 分类id集合
     * @param userId      创建人id
     * @return 数量
     */
    long countNormalDocument(@Param("categoryIds") List<Long> categoryIds, @Param("userId") Long userId);
}
