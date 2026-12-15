package com.huake.erp.bp.dao;


import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.vo.resp.BpCategoryTreeDepthVo;
import com.huake.erp.bp.vo.resp.app.BpAppCategoryRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-12
 */
@Mapper
public interface BpCategoryMapper extends BaseMapper<BpCategory> {

    /**
     * 查询单个父类目录下的所有子目录
     *
     * @param id 父类目id
     * @return 子目录集合
     */
    List<BpCategory> findList(@Param("id") Long id);

    /**
     * 获取所有父节点信息
     *
     * @param id      节点id
     * @param objType 关联类型
     * @param orgId   组织id
     * @return 父节点信息
     */
    List<BpCategory> findList(@Param("id") Long id, @Param("objType") Integer objType, @Param("orgId") Long orgId);

    /**
     * 根据id查询分类信息
     *
     * @param id 分类信息id
     * @return 分类信息
     */
    BpCategory getById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 根据当前节点的父节点查询所有子节点集合
     *
     * @param id 当前节点父节点
     * @return 所有子节点集合
     */
    List<Long> queryChildren(@Param("id") Long id);

    /**
     * 获取树的深度（包含自身）
     *
     * @param id      当前节点
     * @param objType 关联类型
     * @return 树的深度
     */
    BpCategoryTreeDepthVo getTreeDepth(@Param("objType") Integer objType, @Param("id") Long id);

    /**
     * 反向递归判断当前节点的深度
     *
     * @param objType 关联类型
     * @param id      当前节点id
     * @return 树的深度
     */
    int getNodeDepth(@Param("objType") Integer objType, @Param("id") Long id);

    /**
     * app端获取供货商分类列表
     *
     * @param type  业务伙伴类型
     * @param orgId 组织id
     * @return 供货商分类列表
     */
    List<BpAppCategoryRespVo> listAppCategory(@Param("type") Integer type, @Param("orgId") Long orgId);

    /**
     * 根据分类名称查询分类信息
     *
     * @param orgId 组织id
     * @param categoryNames 分类名称
     * @return 分类集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BpCategory> listCategoryByName(@Param("orgId") Long orgId, @Param("categoryNames") List<String> categoryNames);
}
