package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户主营行业关联表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-02-16
 */
@Mapper
public interface CrmBaseIndustryMapper extends BaseMapper<CrmBaseIndustry> {
    @InterceptorIgnore(tenantLine = "true")
    CrmBaseIndustry getByIndustryId(@Param("industryId") Long industryId);

    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("insertBatch") List<CrmBaseIndustry> insertBatch);
}
