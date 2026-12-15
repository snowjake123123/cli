package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.product.vo.req.ProductIndustryPageVo;
import com.huake.erp.product.vo.resp.ProductIndustryDetailRespVo;
import com.huake.erp.product.vo.resp.ProductIndustryDownListVo;
import com.huake.erp.product.vo.resp.ProductIndustryPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 主营行业列表  数据库访问层
 *
 * @author jiangzc
 * @since 2023-02-14
 */
@Mapper
public interface ProductMainIndustryMapper extends JhBaseMapper<ProductMainIndustry> {

    /**
     * 主营行业列表
     *
     * @param reqVo 请求参数
     * @param page  分页模型
     * @return 分页列表数据
     */
    Page<ProductIndustryPageRespVo> pageIndustry(@Param("reqVo") ProductIndustryPageVo reqVo,
                                                 Page<ProductIndustryPageRespVo> page);

    /**
     * 查找子类及自身的分类id
     *
     * @param categoryId 分类id
     * @param orgId      组织id
     * @param tenantId   租户id
     * @return 子类及自身的分类id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectSubset(@Param("categoryId") Long categoryId,
                            @Param("orgId") Long orgId,
                            @Param("tenantId") Long tenantId);

    /**
     * 根据id获取行业信息
     *
     * @param id 行业分类id
     * @return 行业信息详情
     */
    ProductIndustryDetailRespVo getIndustryDetailById(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 所有可用的主营行业列表
     *
     * @param orgId 组织id
     * @return 返回主营行业列表
     */
    List<ProductIndustryPageRespVo> industries(@Param("orgId") Long orgId);

    /**
     * 主营行业被产品使用数量
     *
     * @param idList 主营行业id列表
     * @return 主营行业被供货商使用数量
     */
    Integer productUsed(@Param("idList") List<Long> idList);

    /**
     * 主营行业被供货商使用数量
     *
     * @param idList 主营行业id列表
     * @return 主营行业被供货商使用数量
     */
    Integer supplierUsed(@Param("idList") List<Long> idList);

    /**
     * 主营行业被客户使用数量
     *
     * @param idList 主营行业id列表
     * @return 主营行业被客户使用数量
     */
    Integer customerUsed(@Param("idList") List<Long> idList);

    List<ProductIndustryDownListVo> downList(@Param("brandId") Long brandId, @Param("orgId") Long orgId);

    List<SysBrand> brandDownList(@Param("reqVo") ProductIndustryPageVo industryPageVo);

    List<ProductMainIndustry> listMainIndustryByPdIds(@Param("pdIds") List<Long> pdIds);
}
