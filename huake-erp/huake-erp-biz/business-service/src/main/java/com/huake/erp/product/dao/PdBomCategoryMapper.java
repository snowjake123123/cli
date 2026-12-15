package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.product.entity.PdBomCategory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * bom分类表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Mapper
public interface PdBomCategoryMapper extends BaseMapper<PdBomCategory> {

    /**
     * 查询上级层数
     *
     * @param categoryId 类目id
     * @return 查询上级分类层级
     */
    Integer selectMaxHierarchy(@Param("categoryId") Long categoryId);

    /**
     * 查询所有分类的子分类
     *
     * @param orgId 组织id
     * @param idList 分类id列表
     * @return 子分类列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectChildCategoryId(@Param("orgId") Long orgId, @Param("idList") List<Long> idList);

    List<Long> getAllChildCategoryId(@Param("categoryId") Long categoryId);
}
