package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.entity.ProductIndustryCategory;
import com.huake.erp.product.vo.req.MainIndustryEditCategoryDataVo;
import com.huake.erp.product.vo.resp.ProductCategoryVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行业分类表  数据库访问层
 *
 * @author jiangzc
 * @since 2023-02-02
 */
@Mapper
public interface ProductIndustryCategoryMapper extends BaseMapper<ProductIndustryCategory> {

    /**
     * 查询产品分类子类信息列表
     *
     * @param categoryId 当前分类的Id
     * @return 查询产品分类子类信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<ProductIndustryCategory> getSubclassProductIndustryCategory(
            @Param("categoryId") Long categoryId,
            @Param("orgId") Long orgId, Page<ProductIndustryCategory> page);

    /**
     * 判断分类的层级
     *
     * @param parentId 父节点id
     * @return 当前层级
     */
    Integer judgmentLevel(@Param("parentId") Long parentId);

    /**
     * 根据id获取行业分类
     *
     * @param id 行业分类id
     * @return 行业分类详情
     */
    ProductCategoryVo getCategoryDetailById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 查询自己子集的深度
     *
     * @return 查询自己子集的深度
     */
    Integer judgmentSubsetLevel(@Param("categoryId") Long categoryId);


    List<MainIndustryEditCategoryDataVo> getCategoryByIndustryIds(@Param("idList") List<Long> idList);

    List<DownListVo> getSubCategories(@Param("categoryId") Long categoryId, @Param("orgId") Long orgId);
}
