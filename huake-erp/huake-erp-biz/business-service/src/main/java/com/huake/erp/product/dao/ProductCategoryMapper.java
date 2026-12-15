package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.vo.resp.ProductCategoryVo;
import com.huake.erp.product.vo.resp.ProductPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品分类表  数据库访问层
 *
 * @author jiangzc
 * @since 2023-02-02
 */
@Mapper
public interface ProductCategoryMapper extends BaseMapper<ProductCategory> {

    /**
     * 查询产品分类子类信息列表
     *
     * @param categoryId 当前分类的Id
     * @param orgId      组织id
     * @param page       分页模型
     * @param authIds    不可见分类id
     * @return 查询产品分类子类信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<ProductCategoryVo> getSubclassProductCategory(@Param("categoryId") Long categoryId,
                                                       @Param("orgId") Long orgId,
                                                       Page<ProductCategory> page,
                                                       @Param("authIds") List<Long> authIds,
                                                       @Param("userIds") List<Long> userIds);

    /**
     * 查询产品分类子类信息列表（不分页）
     *
     * @param categoryId 当前分类的Id
     * @param orgId      组织id
     * @param authIds    不可见分类id
     * @param userIds    创建人id集合
     * @return 查询产品分类子类信息列表
     */
    List<ProductCategoryVo> getSubclassProductCategoryList(@Param("categoryId") Long categoryId,
                                                           @Param("orgId") Long orgId,
                                                           @Param("authIds") List<Long> authIds,
                                                           @Param("userIds") List<Long> userIds);

    /**
     * 根据分类获取分类以及子类的数据
     *
     * @param categoryId 产品分类id
     * @param tenantId   租户id
     * @return 分类数据
     */
    List<ProductCategory> getParentAndSonByCategoryId(@Param("categoryId") Long categoryId,
                                                      @Param("tenantId") Long tenantId);


    /**
     * 获取产品分类详情
     *
     * @param id 分类id
     * @return 产品分类
     */
    ProductCategoryVo getCategoryDetailById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 根据产品id获取产品对应的分类信息
     *
     * @param pdIds 产品id集合
     * @return 产品及分类信息
     */
    List<ProductPageRespVo> getCategoryByPdIds(@Param("pdIds") List<Long> pdIds);

    /**
     * 判断分类的层级
     *
     * @param parentId 父节点
     * @return 当前层级
     */
    Integer judgmentLevel(@Param("parentId") Long parentId);

    /**
     * 查询自己和自己的子集的id
     *
     * @param parentId 父节点
     * @param tenantId 租户id
     * @return 返回自己和自己的子集的id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectSubset(@Param("parentId") Long parentId, @Param("tenantId") Long tenantId);

    /**
     * 查询自己子集的深度
     *
     * @param categoryId 分类id
     * @return 查询自己子集的深度
     */
    Integer judgmentSubsetLevel(@Param("categoryId") Long categoryId);

    /**
     * 获取最大排序数据
     *
     * @param parentId 父节点
     * @param orgId    当前组织id
     * @return 排序的最大顺序
     */
    Integer getMaxSortByParentId(@Param("parentId") Long parentId, @Param("orgId") Long orgId);

    /**
     * 通过产品分类名称获取产品分类信息
     *
     * @param categoryName 产品分类汉字
     * @return 满足条件的产品分类信息
     */
    List<ProductCategory> selectCategoryByName(@Param("categoryName") String categoryName);

    /**
     * 获取可见的产品分类
     *
     * @param categoryIds 不可见的节点
     * @param orgId       组织id
     * @return 可见的产品分类
     */
    @InterceptorIgnore(tenantLine = "true")
    List<ProductCategory> selectVisibleCategories(@Param("categoryIds") List<Long> categoryIds,
                                                  @Param("orgId") Long orgId);

    /**
     * 获取用户拥有的叶子结点分类id
     *
     * @param userCategoryIds 用户拥有权限的分类id
     * @return 用户拥有的叶子结点分类id
     */
    List<Long> leafCategoryHandleByCategoryIds(@Param("userCategoryIds") List<Long> userCategoryIds);

    /**
     * 查询分类下可用产品的数量
     *
     * @param categoryIds
     * @return
     */
    Integer getUnUsedCategoryNums(@Param("categoryIds") List<Long> categoryIds);

    List<DownListVo> getSubCategories(@Param("categoryId") Long categoryId, @Param("orgId") Long orgId);
}
