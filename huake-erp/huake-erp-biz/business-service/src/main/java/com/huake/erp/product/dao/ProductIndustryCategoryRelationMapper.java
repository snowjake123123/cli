package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.ProductIndustryCategoryRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 行业分类与主营行业关联表  数据库访问层
 *
 * @author jiangzc
 * @since 2023-02-02
 */
@Mapper
public interface ProductIndustryCategoryRelationMapper extends BaseMapper<ProductIndustryCategoryRelation> {

}
