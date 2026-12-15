package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.entity.PdBaseCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 产品及分类关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Mapper
public interface PdBaseCategoryMapper extends BaseMapper<PdBaseCategory> {

    /**
     * 统计产品数量
     *
     * @param categoryId 分类id
     * @return 产品数量
     */
    long pdInfoCount(@Param("categoryId") Long categoryId);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> selectCategoryByPdId(@Param("pdIds") List<Long> pdIds);

    int saveAll(@Param("categoryList") List<PdBaseCategory> pdBaseCategoryList);
}
