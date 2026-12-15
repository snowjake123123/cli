package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPublicDocCategory;
import com.huake.erp.co.vo.req.CoPublicDocCategorySelVo;
import com.huake.erp.co.vo.resp.CoPublicDocCategoryPageVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 公共文档分类表(CoPublicDocCategory)表数据库访问层
 *
 * @author kimi
 * @since 2023-11-21
 */
@Mapper
public interface CoPublicDocCategoryMapper extends BaseMapper<CoPublicDocCategory> {

    /**
     * 通过ID查询单条数据
     *
     * @param categoryId 主键
     * @return 实例对象
     */
    CoPublicDocCategory getCategoryById(@Param("id") Long categoryId);

    /**
     * 查询指定行数据
     *
     * @return 对象列表
     */
    Page<CoPublicDocCategoryPageVo> page(@Param("vo") CoPublicDocCategorySelVo vo, Page<CoPublicDocCategoryPageVo> page);

    /**
     * 获取最大的父节点分类
     *
     * @param parentId 父节点
     * @param orgId    组织id
     * @return 排序最大的
     */
    Integer getMaxSortByParentId(@Param("parentId") Long parentId, @Param("orgId") Long orgId);

    /**
     * 查询上级层数
     *
     * @param categoryId 类目id
     * @return 查询上级分类层级
     */
    int selectParentNodeSeries(@Param("categoryId") Long categoryId);

    List<CoPublicDocCategory> selectSubordinateCategory(@Param("categoryIds") List<Long> categoryIds);

    List<CoPublicDocCategory> selectParentCategory(@Param("categoryIds") Collection<Long> categoryIds);

    /**
     * 查询下级层数
     *
     * @param categoryId 类目id
     * @return 查询下级分类层级
     */
    Integer selectSubordinateSeries(@Param("categoryId") Long categoryId);

    List<SysUserListVo> creates(@Param("orgId") Long orgId,
                                @Param("categoryIds") List<Long> categoryIds);
}

