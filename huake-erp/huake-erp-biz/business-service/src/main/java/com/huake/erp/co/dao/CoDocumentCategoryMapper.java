package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoDocumentCategory;
import com.huake.erp.co.vo.req.CoDocumentCategoryPageReqVo;
import com.huake.erp.co.vo.resp.CoDocumentCategoryPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 文档分类表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@Mapper
public interface CoDocumentCategoryMapper extends BaseMapper<CoDocumentCategory> {

    /**
     * 分页获取文档分类数据
     *
     * @param page      分页数据
     * @param pageReqVo 请求数据
     * @return 文档分类数据
     */
    Page<CoDocumentCategoryPageVo> page(
            @Param("page") Page<CoDocumentCategoryPageVo> page,
            @Param("selVo") CoDocumentCategoryPageReqVo pageReqVo);

    /**
     * 查询上级层数
     *
     * @param categoryId 类目id
     * @return 查询上级分类层级
     */
    Integer selectMaxHierarchy(@Param("categoryId") Long categoryId);

    /**
     * 查询下级层数
     *
     * @param categoryId 类目id
     * @return 查询下级分类层级
     */
    Integer selectMaxSubordinate(@Param("categoryId") Long categoryId);

    /**
     * 获取子级分类
     *
     * @param categoryIds 类目id
     * @return 子级分类
     */
    List<CoDocumentCategory> selectChildCategory(@Param("categoryIds") List<Long> categoryIds);

    /**
     * 根据主键id获取数据
     *
     * @param categoryId 分类id
     * @return 详情信息
     */
    CoDocumentCategoryPageVo selectByPrimaryKey(@Param("categoryId") Long categoryId);

    /**
     * 获取最大的父节点分类
     *
     * @param parentId 父节点
     * @param orgId    组织id
     * @return 排序最大的
     */
    Integer getMaxSortByParentId(@Param("parentId") Long parentId, @Param("orgId") Long orgId);

    /**
     * 根据组织id获取所有的文档分类信息
     *
     * @param orgIds 组织id集合
     * @return 文档分类信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CoDocumentCategory> selectByOrgIdList(@Param("orgIds") Set<Long> orgIds);
}
