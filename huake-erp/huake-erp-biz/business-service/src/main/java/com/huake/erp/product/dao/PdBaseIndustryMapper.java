package com.huake.erp.product.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.product.entity.PdBaseIndustry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 产品主营行业联系表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-16
 */
@Mapper
public interface PdBaseIndustryMapper extends BaseMapper<PdBaseIndustry> {

    @InterceptorIgnore(tenantLine = "true")
    long countByPdId(@Param("pdId") Long pdId);
}
