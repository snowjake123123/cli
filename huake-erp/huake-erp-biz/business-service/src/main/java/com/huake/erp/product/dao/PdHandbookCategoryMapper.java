package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdHandbookCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Mapper
public interface PdHandbookCategoryMapper extends BaseMapper<PdHandbookCategory> {

    /**
     * 根据分类id集合获取分类下所有产品手册id集合
     *
     * @param categoryIds 分类id集合
     * @param orgId       组织id
     * @return 产品手册id集合
     */
    List<Long> listHandbookIdsByCategoryIds(@Param("categoryIds") List<Long> categoryIds,
                                            @Param("deptOrUserIds") List<Long> deptOrUserIds,
                                            @Param("orgId") Long orgId);

    List<PdHandbookCategory> listByHandBookIds(@Param("handBookIds") List<Long> handBookIds, @Param("orgId") Long orgId);
}
