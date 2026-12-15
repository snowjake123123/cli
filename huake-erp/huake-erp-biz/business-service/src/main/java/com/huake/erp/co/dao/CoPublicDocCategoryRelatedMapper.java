package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoPublicDocCategoryRelated;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公共文档分类关联数据层
 *
 * @author kimi
 * @since 2023-12-21
 **/
@Mapper
public interface CoPublicDocCategoryRelatedMapper extends BaseMapper<CoPublicDocCategoryRelated> {

    /**
     * 获取分类下正常档案的数据
     *
     * @param categoryIds 分类id集合
     * @param userId      创建人id
     * @return 数量
     */
    long countNormalDocument(@Param("categoryIds") List<Long> categoryIds, @Param("userId") Long userId);
}
