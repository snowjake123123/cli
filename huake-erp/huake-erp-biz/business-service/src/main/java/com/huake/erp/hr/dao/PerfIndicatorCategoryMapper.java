package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.PerfIndicatorCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 绩效指标分类信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Mapper
public interface PerfIndicatorCategoryMapper extends BaseMapper<PerfIndicatorCategory> {

    /**
     * 根据父节点查询最大层级
     *
     * @param categoryId 分类节点
     * @return 最大层级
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
}
