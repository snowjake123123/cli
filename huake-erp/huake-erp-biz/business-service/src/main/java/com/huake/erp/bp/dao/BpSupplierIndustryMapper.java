package com.huake.erp.bp.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.bp.entity.BpSupplierIndustry;
import com.huake.erp.bp.vo.resp.BpSupplierIndustryRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-31
 */
@Mapper
public interface BpSupplierIndustryMapper extends BaseMapper<BpSupplierIndustry> {


    /**
     * 批量插入供货商主营行业关系信息
     *
     * @param industryList 供货商主营行业信息集合
     * @return 成功添加数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertBatch(@Param("industryList") List<BpSupplierIndustry> industryList);

    /**
     * 批量删除供货商主营行业相关联信息
     *
     * @param ids 供货商id
     * @return 成功删除条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int removeBatchIds(@Param("ids") List<Long> ids);

    /**
     * 根据供货商id查询主营行业信息
     *
     * @param id 供货商id
     * @return 主营行业信息
     */
    List<BpSupplierIndustryRespVo> findBySupplierId(@Param("id") Long id);
}
